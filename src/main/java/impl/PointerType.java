package impl; // 确保这是你存放类型的包名

import framework.lang.Type;
import java.util.Objects;

/**
 * 代表指针类型。
 * 它包含一个 "referenced type"，即它所指向的类型。
 */
public class PointerType implements Type {

    // 它所指向的类型
    private final Type referencedType;

    public PointerType(Type referencedType) {
        this.referencedType = referencedType;
    }

    public Type getReferencedType() {
        return referencedType;
    }

    /**
     * 实现 prettyPrint 方法。
     * 格式要求为: R*
     * R 是被指向类型的 prettyPrint() 结果。
     */
    @Override
    public String prettyPrint() {
        // 递归调用 referencedType 的 prettyPrint
        return referencedType.prettyPrint() + "*";
    }




    // (推荐) 覆盖 equals 和 hashCode，方便后续进行类型比较
//    @Override
//    public boolean equals(Object o) {
//        if (this == o) return true;
//        if (o == null || getClass() != o.getClass()) return false;
//        PointerType that = (PointerType) o;
//        // 两个指针类型相等，当且仅当它们指向的类型相等
//        return Objects.equals(referencedType, that.referencedType);
//    }
//
//    @Override
//    public int hashCode() {
//        return Objects.hash(referencedType);
//    }
//
//    @Override
//    public String toString() {
//        // 方便调试
//        return prettyPrint();
//    }
}