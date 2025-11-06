package impl;

import framework.lang.Type;

public class ArrayType implements Type {
    private final Type elementType;
    private final int length;
    public ArrayType(Type elementType, int length) {

        this.elementType = elementType;
        this.length = length;
    }

    public Type getElementType() {
        return elementType;
    }

    public int getLength() {
        return length;
    }
    @Override
    public String prettyPrint() {
        // 递归调用 elementType 的 prettyPrint
        return elementType.prettyPrint() + "[" + length + "]";
    }
//    @Override
//    public boolean equals(Object o) {
//        if (this == o) return true;
//        if (o == null || getClass() != o.getClass()) return false;
//        ArrayType arrayType = (ArrayType) o;
//        // 两个数组类型相等，当且仅当它们的长度和元素类型都相等
//        return length == arrayType.length &&
//                Objects.equals(elementType, arrayType.elementType);
//    }
//
//    @Override
//    public int hashCode() {
//        return Objects.hash(elementType, length);
//    }
//
//    @Override
//    public String toString() {
//        // 方便调试
//        return prettyPrint();
//    }
}
