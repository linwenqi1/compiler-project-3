package impl;
import impl.Symbol; // 假设你创建了上面的类
import java.util.HashMap;
import java.util.Map;
import java.util.Stack;


public class SymbolTable {

    // 栈 1: 用于变量和函数 ("other" namespace)
    private Stack<Map<String, Symbol>> varFuncStack;

    // 栈 2: 用于结构体标签 ("tag" namespace)
    private Stack<Map<String, Symbol>> tagStack;

    public SymbolTable() {
        this.varFuncStack = new Stack<>();
        this.tagStack = new Stack<>();
    }

    /**
     * 进入一个新的作用域 (e.g., 进入函数体或 '{' 块)。
     * 为两个命名空间栈都推入一个新的 Map。
     */
    public void enterScope() {
        varFuncStack.push(new HashMap<>());
        tagStack.push(new HashMap<>());
    }

    /**
     * 退出当前作用域 (e.g., 离开函数体或 '}' 块)。
     * 弹出两个栈的栈顶 Map。
     */
    public void exitScope() {
        if (!varFuncStack.isEmpty()) {
            varFuncStack.pop();
        }
        if (!tagStack.isEmpty()) {
            tagStack.pop();
        }
    }

    // --- "Other" Namespace (Variables/Functions) ---

    /**
     * 尝试将一个变量/函数符号放入"当前作用域"。
     * 在放入前，它会检查"当前作用域"是否已存在同名符号。
     *
     * @return true 如果成功放入, false 如果发生重定义 (Redefinition Error)
     */
    public boolean putVarFunc(Symbol symbol) {
        Map<String, Symbol> currentScope = varFuncStack.peek();
        if (currentScope.containsKey(symbol.getName())) {
            // 错误: 在同一作用域内重定义
            return false;
        }
        currentScope.put(symbol.getName(), symbol);
        return true;
    }

    /**
     * 查找一个变量/函数。
     * 它从"当前作用域"(栈顶)开始，向"外层作用域"(栈底)搜索。
     * 这实现了 "hiding" (隐藏) 规则 。
     *
     * @return 找到的 Symbol，或 null (Undeclared Use Error)
     */
    public Symbol findVarFunc(String name) {
        for (int i = varFuncStack.size() - 1; i >= 0; i--) {
            Map<String, Symbol> scope = varFuncStack.get(i);
            if (scope.containsKey(name)) {
                return scope.get(name);
            }
        }
        return null; // 未找到
    }

    // --- "Tag" Namespace (Struct Tags) ---

    /**
     * 尝试将一个结构体标签符号放入"当前作用域"。
     * 检查"当前作用域"是否已存在同名标签。
     */
    public boolean putTag(Symbol symbol) {
        Map<String, Symbol> currentScope = tagStack.peek();
        if (currentScope.containsKey(symbol.getName())) {
            return false;
        }
        currentScope.put(symbol.getName(), symbol);
        return true;
    }


    public Symbol findTag(String name) {
        for (int i = tagStack.size() - 1; i >= 0; i--) {
            Map<String, Symbol> scope = tagStack.get(i);
            if (scope.containsKey(name)) {
                return scope.get(name);
            }
        }
        return null; // 未找到
    }

    /**

     * (重要)
     * 当你解析 "struct T;" 或 "struct T { ... }" 时：
     * 1. 调用 findTag("T") 查找 T 是否已存在。
     * 2. 如果不存在:
     * a. 创建一个新的 StructureType("T")。
     * b. 创建一个新的 Symbol("T", structureType, ...)。
     * c. 调用 putTag(symbol)。
     * 3. 如果存在:
     * a. 获取它 (Symbol s = findTag("T"))。
     * b. 确保 (StructureType)s.getType() 是你正在操作的对象。
     * c. (如果解析的是 {...} ) 检查 s.getType().isComplete()，如果
     * 已经是 true，则报告 Redeclaration Error [cite: 184]。
     */
}