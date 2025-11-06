package impl; // 确保这是你存放类型的包名

import framework.lang.Type;
import java.util.Objects;


public class PrimitiveType implements Type {

    private final String name;

    // 1. 构造函数设为私有
    private PrimitiveType(String name) {
        this.name = name;
    }

    // 2. 提供两个公开的、静态的、最终的实例 (单例)
    // 这对应了基础类型 int 和 char
    public static final PrimitiveType INT = new PrimitiveType("int");
    public static final PrimitiveType CHAR = new PrimitiveType("char");

    /**
     * 实现 prettyPrint 方法，返回类型的名称。
     * 格式要求为 "int" 或 "char" 。
     */
    @Override
    public String prettyPrint() {
        return this.name;
    }

    /**
     * fullPrint 方法使用 Type 接口中的默认实现 。
     * 它会调用 prettyPrint()。
     */
    // @Override
    // public String fullPrint() {
    //     return prettyPrint(); // 默认实现就是这个
    // }

//    @Override
//    public boolean equals(Object o) {
//        // 因为是单例，可以直接用 == 比较内存地址
//        if (this == o) return true;
//        if (o == null || getClass() != o.getClass()) return false;
//        PrimitiveType that = (PrimitiveType) o;
//        return name.equals(that.name);
//    }
//
//    @Override
//    public int hashCode() {
//        return Objects.hash(name);
//    }
//
//    @Override
//    public String toString() {
//        // 方便调试
//        return prettyPrint();
//    }
}