package impl;

import framework.lang.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 代表结构体类型。
 * * 关键点:
 * 1. 结构体有 "tag" (名字)。
 * 2. 结构体有 "incomplete" 和 "complete" 状态。
 * 3. 结构体在被定义其内容 (members) 之前是 incomplete 。
 * 4. 符号表需要负责管理 scope 和 tag，确保同一 scope 内的同一 tag
 * 指向同一个 StructureType 实例 。
 * 5. 不同 scope 或不同 tag 声明的是不同的类型。
 */
public class StructureType implements Type {

    private final String tag;
    private final List<Member> members = new ArrayList<>();
    private boolean isComplete = false;

    /**
     * 内部类，用于存储成员信息
     */
    public static class Member {
        public final Type type;
        public final String name;

        public Member(Type type, String name) {
            this.type = type;
            this.name = name;
        }
    }

    /**
     * 构造函数只接收 tag。
     * 结构体在创建时总是 "incomplete" 的。
     */
    public StructureType(String tag) {
        this.tag = tag;
    }

    /**
     * "定义" 结构体的内容。
     * 当 Visitor 解析完 struct T { ... } 的花括号内容时调用此方法。
     *
     * @param memberList 解析到的成员列表
     */
    public void defineMembers(List<Member> memberList) {
        // 文档规定，一个结构体内容最多被定义一次 [cite: 88]
        // 你的 Visitor 应该在调用此方法前检查 isComplete()，
        // 如果已经是 true，则报告 Redeclaration Error (3.3)。
        if (!this.isComplete) {
            this.members.addAll(memberList);
            this.isComplete = true;
        }
    }

    public String getTag() {
        return tag;
    }

    public List<Member> getMembers() {
        return members;
    }

    public boolean isComplete() {
        return isComplete;
    }

    /**
     * 实现 prettyPrint 方法。
     * 格式要求为: struct T
     */
    @Override
    public String prettyPrint() {
        return "struct " + tag; // [cite: 341]
    }

    /**
     * 实现 fullPrint 方法。
     * 格式要求为: struct T{T1 M1;...; Tn Mn;} [cite: 342]
     * 如果结构体不完整，则退回 (fallback) 到 prettyPrint。
     */
    @Override
    public String fullPrint() {

        if (!isComplete) {
            return prettyPrint();
        }

        StringBuilder sb = new StringBuilder();
        // 打印 "struct T"
        sb.append(prettyPrint());
        sb.append("{");

        for (Member member : members) {
            sb.append(member.type.prettyPrint());
            sb.append(" ");
            sb.append(member.name);
            sb.append(";");
        }

        sb.append("}");
        return sb.toString();
    }

    /**
     * 两个 StructureType 是否相等，应由符号表通过作用域来管理。
     * 在类型系统层面，我们不覆盖 equals/hashCode，
     * 以便依赖 "引用相等性" (this == o)。
     * * 符号表在查找 "struct T" 时，必须返回在当前 scope 可见的那个
     * 唯一的 Java 对象实例。
     */

    @Override
    public String toString() {
        // 方便调试
        return fullPrint();
    }
}