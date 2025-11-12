package impl;

import framework.AbstractGrader;
import framework.lang.Type;
import generated.Splc.SplcBaseVisitor;
import generated.Splc.SplcParser;
import org.antlr.v4.runtime.Token;
import framework.project3.Project3SemanticError;
import org.antlr.v4.runtime.tree.TerminalNode;

import java.util.*;


public class SemanticVisitor extends SplcBaseVisitor<Type> {

    protected final AbstractGrader grader;
    protected final SymbolTable symbolTable;

    private final Map<String, Type> globalVariables;
    private final Map<String, Type> globalFunctions;

    private final ArrayList<Pair<Type, TerminalNode>> TentativeDefinedSymbols;
    /**
     * 构造函数
     */
    public SemanticVisitor(AbstractGrader grader) {
        this.grader = grader;
        this.symbolTable = new SymbolTable();
        this.globalVariables = new LinkedHashMap<>();
        this.globalFunctions = new LinkedHashMap<>();
        this.TentativeDefinedSymbols = new ArrayList<>();
    }


    public Map<String, Type> getGlobalVariables() {
        return this.globalVariables;
    }

    public Map<String, Type> getGlobalFunctions() {
        return this.globalFunctions;
    }

    public SymbolTable getSymbolTable() {
        return this.symbolTable;
    }

    /**
     * 辅助函数：访问函数参数列表，*仅*返回类型列表。
     * 用于创建 FunctionType。
     */
    public List<Type> vFuncArgs(SplcParser.FuncArgsContext ctx) {
        List<Type> paramTypes = new ArrayList<>();
        if (ctx == null || ctx.specifier().isEmpty()) {
            return paramTypes; // 没有参数
        }
        for (int i = 0; i < ctx.specifier().size(); i++) {
            Type baseType = visit(ctx.specifier(i));
            Type finalType = buildTypeFromVarDec(baseType, ctx.varDec(i));
            paramTypes.add(finalType);
        }
        return paramTypes;
    }
    /**
     * 辅助函数：访问函数参数列表，并将它们注册到*当前作用域*。
     * 用于函数定义。它只被函数定义调用，以填充函数体内部的作用域。
     */
    private void registerFuncArgs(SplcParser.FuncArgsContext ctx) {
        if (ctx == null || ctx.specifier().isEmpty()) {
            return; // 没有参数
        }

        for (int i = 0; i < ctx.specifier().size(); i++) {
            Type baseType = visit(ctx.specifier(i));
            SplcParser.VarDecContext varDecCtx = ctx.varDec(i);

            Type finalType = buildTypeFromVarDec(baseType, varDecCtx);
            TerminalNode idNode = getIdentifierNode(varDecCtx);
            String paramName = idNode.getText();

            // 检查参数类型是否不完整 (Error 3.4)
            if (isTypeIncomplete(finalType)) {
                grader.reportSemanticError(Project3SemanticError.definitionIncomplete(idNode));
            }

            // 注册到当前（函数）作用域
            Symbol paramSymbol = new Symbol(paramName, finalType);
            if (!symbolTable.putVarFunc(paramSymbol)) {
                // 检查参数重定义 (Error 3.2)
                grader.reportSemanticError(Project3SemanticError.redefinition(idNode));
            }
        }
    }
    // --- Visitor 方法实现 ---

    /**
     * 访问 Program (AST 的根节点)
     */
    @Override
    public Type visitProgram(SplcParser.ProgramContext ctx) {
        // 进入全局 (文件) 作用域
        symbolTable.enterScope();

        // 遍历所有的全局定义 (globalDef)
        super.visitProgram(ctx);

        for(Pair pair: TentativeDefinedSymbols){
            Type type = (Type)pair.first;
            TerminalNode terminalNode = (TerminalNode) pair.second;
            if (type instanceof StructureType && !((StructureType) type).isComplete()){
                grader.reportSemanticError(Project3SemanticError.definitionIncomplete(terminalNode));
            }
        }

        // 退出全局作用域
        symbolTable.exitScope();

        return null; // Program 节点本身没有类型
    }

    /**
     * 访问全局定义 (Global Definition)。
     * 职责：分发到四种不同的全局定义/声明。
     */
    @Override
    public Type visitGlobalDef(SplcParser.GlobalDefContext ctx) {

        // 1. 获取基础类型（所有分支都需要）
        Type baseType = visit(ctx.specifier());
        TerminalNode idNode = ctx.Identifier(); // 函数名或 struct 标签

        // --- 分支 1: 函数定义 ---
        // (specifier Identifier LPAREN funcArgs RPAREN LBRACE ...)
        if (ctx.LBRACE() != null) {
            String funcName = idNode.getText();
            List<Type> paramTypes = vFuncArgs(ctx.funcArgs());
            Type funcType = new FunctionType(baseType, paramTypes);

            // 检查符号表中是否已存在
            Symbol existing = symbolTable.findVarFunc(funcName);

            if (existing != null) {
                // 如果已存在，检查它是否已经被"定义"过
                if (existing.isDefined()) {
                    // 之前已经是完整定义了 -> 重定义错误 [cite: 158]
                    grader.reportSemanticError(Project3SemanticError.redefinition(idNode));
                } else {
                    // 之前只是"声明"，现在是首次"定义" -> 合法
                    // 将其标记为已定义
                    existing.setDefined(true);
                }
            } else {
                Symbol funcSymbol = new Symbol(funcName, funcType,true);
                symbolTable.putVarFunc(funcSymbol);
            }

            globalFunctions.put(funcName, funcType);

            // 处理函数体作用域、参数注册，并遍历函数体语句以触发语义检查
            symbolTable.enterScope();
            registerFuncArgs(ctx.funcArgs());
            // 遍历并访问函数体的每一条语句
            for (SplcParser.StatementContext stmt : ctx.statement()) {
                visit(stmt);
            }
            symbolTable.exitScope();
            return null;
        }

        // --- 分支 2: 全局变量定义 ---
        // (specifier varDec SEMI)
        if (ctx.varDec() != null) {
            SplcParser.VarDecContext varDecCtx = ctx.varDec();

            // 2a. 构造最终类型 (e.g., int, int*, int[10])
            Type finalType = buildTypeFromVarDec(baseType, varDecCtx);

            // 2b. 获取标识符
            TerminalNode varIdNode = getIdentifierNode(varDecCtx);
            String varName = varIdNode.getText();

            // 2c. 检查 Error 3.4: Definition of incomplete type
            boolean isTypeComplete = true;
            if (isTypeIncomplete(finalType)) {
                if(isTentativeDefinition(finalType, varIdNode)){
                    isTypeComplete = false;
                }
                else {
                    grader.reportSemanticError(Project3SemanticError.definitionIncomplete(varIdNode));
                }
            }

            // 2d. 检查 Error 3.2: Redefinition
            Symbol symbol = new Symbol(varName, finalType,  isTypeComplete);
            if (!symbolTable.putVarFunc(symbol)) {
                grader.reportSemanticError(Project3SemanticError.redefinition(varIdNode));
            }

            // 2e. 存入全局 Map
            globalVariables.put(varName, finalType);

            return null;
        }

        // --- 分支 3: 函数声明 ---
        // (specifier Identifier LPAREN funcArgs RPAREN SEMI)
        if (ctx.LPAREN() != null) {
            String funcName = idNode.getText();
            List<Type> paramTypes = vFuncArgs(ctx.funcArgs());
            Type funcType = new FunctionType(baseType, paramTypes);

            // 检查 Error 3.3: Redeclaration
            // Splc 规定同名函数声明只能出现一次 [cite: 32]
            if (symbolTable.findVarFunc(funcName) != null) {
                grader.reportSemanticError(Project3SemanticError.redeclaration(idNode));
            } else {
                // 注册新符号，标记为 "尚未定义" (false)
                Symbol funcSymbol = new Symbol(funcName, funcType,  false);
                symbolTable.putVarFunc(funcSymbol);
            }
            globalFunctions.put(funcName, funcType);
            return null;
        }

        // --- 分支 4: 结构体声明 (specifier SEMI) ---
        // 所有必要的逻辑（注册 tag）已在 `visit(ctx.specifier())`中处理完毕了。
        return null;
    }
    private boolean isInsideStructDefinition = false;
    @Override
    public Type visitSpecifier(SplcParser.SpecifierContext ctx) {
        if (ctx.INT() != null) {
            return PrimitiveType.INT; // 返回 int 单例
        }
        if (ctx.CHAR() != null) {
            return PrimitiveType.CHAR; // 返回 char 单例
        }
        if (ctx.STRUCT() != null) {
            Token tagToken = ctx.Identifier().getSymbol();
            String tagName = tagToken.getText();

            // "在一个完整结构体声明的成员列表中,重新对该tag进行完整结构体声明"
            if (isInsideStructDefinition && ctx.LBRACE() != null) {
                // 我们正在解析一个成员，并且这个成员本身是一个 *完整* 的结构体定义。
                // 检查这个标签是否已经可见
                Symbol existing = symbolTable.findTag(tagName);
                if (existing != null) {
                    grader.reportSemanticError(Project3SemanticError.redeclaration(ctx.Identifier()));
                    return null;
                }
            }


            // 在 "tag" 命名空间中查找该结构体
            Symbol tagS = symbolTable.findTag(tagName);
            StructureType structType;
            if (tagS == null) {
                //struct not found, create one as incompleted
                structType = new StructureType(tagName);
                Symbol newTagSymbol = new Symbol(tagName, structType);
                symbolTable.putTag(newTagSymbol);
            } else {
//                if (tagS.getType() instanceof StructureType) {
                    structType = (StructureType) tagS.getType();
//                }
            }
            if (ctx.LBRACE() != null) {
                // 这是一个 "完整结构体"

                if (structType.isComplete()) {
                    grader.reportSemanticError(Project3SemanticError.redeclaration(ctx.Identifier()));
                    return structType;
                }
                boolean previousFlagState = isInsideStructDefinition;
                isInsideStructDefinition = true; // <-- 进入结构体定义

                List<StructureType.Member> members = new ArrayList<>();
                Set<String> memberNames = new HashSet<>();

                // 获取成员列表
                List<SplcParser.SpecifierContext> memberSpecs = ctx.specifier();
                List<SplcParser.VarDecContext> memberVarDecs = ctx.varDec();

                // 遍历所有成员 (specifier varDec SEMI)
                for (int i = 0; i < memberSpecs.size(); i++) {
                    SplcParser.SpecifierContext specCtx = memberSpecs.get(i);
                    SplcParser.VarDecContext varDecCtx = memberVarDecs.get(i);

                    Type baseType = visit(specCtx);

                    // 2. 结合 varDec (数组/指针) 构造最终类型
                    Type finalType = buildTypeFromVarDec(baseType, varDecCtx);
                    TerminalNode idNode = getIdentifierNode(varDecCtx);
                    String name = idNode.getText();
                    Token nameToken = idNode.getSymbol();

                    if (!memberNames.add(name)) {
                        grader.reportSemanticError(
                                Project3SemanticError.memberDuplicate(varDecCtx.Identifier())
                        );
                    }

                    // (我们需要一个辅助函数来检查类型是否不完整)
                    if (isTypeIncomplete(finalType)) {
                        grader.reportSemanticError(
                                Project3SemanticError.memberIncomplete(varDecCtx.Identifier())
                        );
                    }

                    members.add(new StructureType.Member(finalType, name));
                }
                isInsideStructDefinition = previousFlagState; // <-- 退出结构体定义

                structType.defineMembers(members);
            }

            return structType;
        }
        return null;
    }

    @Override
    public Type visitVarDecStmt(SplcParser.VarDecStmtContext ctx) {
        // 1. 获取基础类型 (e.g., INT, CHAR, struct T)
        Type baseType = visit(ctx.specifier());

        SplcParser.VarDecContext varDecCtx = ctx.varDec();

        // 2. 构造最终类型 (e.g., int, int*, int[10])
        Type finalType = buildTypeFromVarDec(baseType, varDecCtx);

        // 3. 获取标识符
        TerminalNode idNode = getIdentifierNode(varDecCtx);
        String varName = idNode.getText();

        // (调用你之前编写的 isTypeIncomplete 辅助函数)
        if (isTypeIncomplete(finalType)) {
            grader.reportSemanticError(Project3SemanticError.definitionIncomplete(idNode));
            return null;

        }

        // 5. 创建并注册符号
        Symbol symbol = new Symbol(varName, finalType);

        //    putVarFunc 会检查当前作用域（栈顶）
        if (!symbolTable.putVarFunc(symbol)) {
            grader.reportSemanticError(Project3SemanticError.redefinition(idNode));
        }


        return null; // 语句没有类型
    }
    @Override
    public Type visitBlockStmt(SplcParser.BlockStmtContext ctx) {
        // 1. 进入新作用域（块作用域）
        symbolTable.enterScope();

        // 2. 递归访问块内的所有语句
        //    这会触发 visitVarDecStmt, visitIfStmt, visitExprStmt 等
        super.visitBlockStmt(ctx); // visitChildren(ctx) 也可以

        // 3. 退出当前作用域
        symbolTable.exitScope();

        return null; // 语句没有类型
    }
    @Override
    public Type visitExpression(SplcParser.ExpressionContext ctx) {
        // --- 基本情况 (Base Cases) ---
        // 情况 1: 变量使用 (e.g., "x")
        // (Identifier 存在，但 LPAREN, DOT, ARROW 不存在)
        if (ctx.Identifier() != null && ctx.LPAREN() == null && ctx.DOT() == null && ctx.ARROW() == null) {
            Token idToken = ctx.Identifier().getSymbol();
            String name = idToken.getText();

            // 在 "other" 命名空间中查找变量/函数
            Symbol symbol = symbolTable.findVarFunc(name);
            if (symbol == null) {
                grader.reportSemanticError(Project3SemanticError.undeclaredUse(ctx.Identifier()));
                return null;
            }
            // (P4 任务: 检查 symbol.getType() 是不是函数)
            return symbol.getType(); // 返回找到的变量类型
        }

        // 情况 2: 字面量
        if (ctx.Number() != null) {
            return PrimitiveType.INT; // 数字总是 int 类型
        }
        if (ctx.Char() != null) {
            return PrimitiveType.CHAR; // 字符总是 char 类型
        }

        // --- 递归情况 (Recursive Cases) ---

        // 情况 3: 函数调用 (e.g., "func(a, b)")
        if (ctx.Identifier() != null && ctx.LPAREN() != null) {
            Token idToken = ctx.Identifier().getSymbol();
            String funcName = idToken.getText();

            // 检查函数名是否已声明
            Symbol symbol = symbolTable.findVarFunc(funcName);

            // 检查错误 3.1: Undeclared Use Error
            if (symbol == null) {
                grader.reportSemanticError(Project3SemanticError.undeclaredUse(ctx.Identifier()));
                return null;
            }

            // (P4 任务: 检查 symbol.getType() 是否是 FunctionType)
            // Type funcType = symbol.getType(); ...

            // 递归访问所有参数表达式，以检查它们内部的 Undeclared Use
            for (SplcParser.ExpressionContext argExpr : ctx.expression()) {
                visit(argExpr);
            }

            return null; // Project3 中返回 null 即可
        }

        // 情况 4: 结构体成员访问 (e.g., "var.c" or "ptr->c")
        if (ctx.DOT() != null || ctx.ARROW() != null) {
            // "对于结构体成员的使用并不在本次Project 的处理范围之内。"
            // 我们仍然需要访问左侧表达式 (e.g., "var" 或 "ptr")
            visit(ctx.expression(0));
            // 我们 *不* 检查右侧的 Identifier
            return null;
        }

        // 情况 5: 所有其他情况 (a + b, a[b], (a), ++a, a++, a = b)
        // 这将自动触发 visit 调用，直到它们命中上述的基本情况。
        return visitChildren(ctx);
    }
    @Override
    public Type visitIfStmt(SplcParser.IfStmtContext ctx) {
        // 1. 访问条件表达式，这会触发 visitExpression
        visit(ctx.expression());

        // 2. 访问 "then" 语句
        visit(ctx.statement(0));

        // 3. 访问 "else" 语句 (如果存在)
        if (ctx.ELSE() != null) {
            visit(ctx.statement(1));
        }

        return null; // 语句没有类型
    }
    @Override
    public Type visitWhileStmt(SplcParser.WhileStmtContext ctx) {
        // 1. 访问条件表达式
        visit(ctx.expression());

        // 2. 访问循环体
        visit(ctx.statement());

        return null; // 语句没有类型
    }
    @Override
    public Type visitReturnStmt(SplcParser.ReturnStmtContext ctx) {
        // 1. 访问返回值表达式
        visit(ctx.expression());

        return null; // 语句没有类型
    }
    @Override
    public Type visitExprStmt(SplcParser.ExprStmtContext ctx) {
        // 1. 访问表达式
        visit(ctx.expression());

        return null; // 语句没有类型
    }


    private boolean isTypeIncomplete(Type type) {
        if (type instanceof StructureType) {
            return !((StructureType) type).isComplete();
        }
        if (type instanceof ArrayType) {
            return isTypeIncomplete(((ArrayType) type).getElementType());
        }
        if (type instanceof PointerType) {
            Type referencedType = ((PointerType) type).getReferencedType();
            if (referencedType instanceof PointerType) {
                return false;
            }
            if (referencedType instanceof StructureType) {
                return false;
            }
            if (referencedType instanceof ArrayType) {
                return isTypeIncomplete(((ArrayType) referencedType).getElementType());
            }
        }
        return false;
    }

    private boolean isTentativeDefinition(Type type, TerminalNode terminalNode) {
        if (type instanceof StructureType) {
            TentativeDefinedSymbols.add(new Pair(type, terminalNode));
            return true;
        }
        return false;
    }

    private Type buildTypeFromVarDec(Type baseType, SplcParser.VarDecContext ctx) {

        if (ctx.Identifier() != null) {
            return baseType;
        }

        if (ctx.LPAREN() != null) {
            // 括号不改变类型，仅改变结合顺序
            return buildTypeFromVarDec(baseType, ctx.varDec());
        }

        if (ctx.STAR() != null) {
            // 指针修饰符：先把 baseType 提升为指针，再向内递归
            return buildTypeFromVarDec(new PointerType(baseType), ctx.varDec());
        }

        if (ctx.LBRACK() != null) {
            // 数组修饰符：先把 baseType 提升为数组，再向内递归
            int length = Integer.parseInt(ctx.Number().getText());
            return buildTypeFromVarDec(new ArrayType(baseType, length), ctx.varDec());
        }

        return baseType;
    }

    /**
     * 辅助函数：递归地从 varDec 树中提取标识符的名称。
     *
     * @param ctx 当前的 varDec 节点
     * @return 标识符的 Token
     */
    private TerminalNode getIdentifierNode(SplcParser.VarDecContext ctx) {
        if (ctx.Identifier() != null) {
            return ctx.Identifier();
        }
        return getIdentifierNode(ctx.varDec());
    }




}