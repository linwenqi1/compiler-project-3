package impl;

import framework.AbstractCompiler;
import framework.AbstractGrader;
import framework.lang.Type;
import framework.project3.Project3SemanticError;
import generated.Splc.SplcBaseVisitor;
import generated.Splc.SplcLexer;
import generated.Splc.SplcParser;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class Compiler extends AbstractCompiler {
    public Compiler(AbstractGrader grader) {
        super(grader);
    }

    @Override
    public void start() throws IOException {
        CharStream input = CharStreams.fromStream(this.grader.getSourceStream());
        SplcLexer lexer = new SplcLexer(input);
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        SplcParser parser = new SplcParser(tokens);

        SplcParser.ProgramContext program = parser.program();
        SemanticVisitor visitor = new SemanticVisitor(grader);
        visitor.visit(program);
        Map<String, Type> globalVariables = visitor.getGlobalVariables();
        Map<String, Type> globalFunctions = visitor.getGlobalFunctions();


        grader.print("Variables:\n");
        for (Map.Entry<String, Type> entry : globalVariables.entrySet()) {
            grader.print(entry.getKey() + ": " + entry.getValue().fullPrint() + "\n");
        }
        grader.print("\n");

        grader.print("Functions:\n");
        for (Map.Entry<String, Type> entry : globalFunctions.entrySet()) {
            grader.print(entry.getKey() + ": " + entry.getValue().fullPrint() + "\n");
        }
    }
}
