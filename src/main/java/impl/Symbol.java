package impl;
import framework.lang.Type;
import org.antlr.v4.runtime.Token;

/**
 * 符号表条目，存储标识符的详细信息。
 */
public class Symbol {
    private final String name;
    private final Type type;
    private boolean isDefined;

    public Symbol(String name, Type type)
                   {
        this.name = name;
        this.type = type;
    }
    public Symbol(String name, Type type,boolean isDefined)
    {
        this.name = name;
        this.type = type;
        this.isDefined = isDefined;
    }

    public String getName() { return name; }
    public Type getType() { return type; }
    public boolean isDefined() { return isDefined; }
    public void setDefined(boolean defined) { isDefined = defined; }
}