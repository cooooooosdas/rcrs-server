import java.util.*;
import java.util.Map.Entry;

public class CollectionPractice {

    public static void main(String[] args) {
        System.out.println("===== 1. List 练习 =====");
        List<String> cities = new ArrayList<>();
        cities.add("北京");
        cities.add("上海");
        cities.add("广州");
        cities.add("深圳");
        cities.add("杭州");
        System.out.println("城市列表：");
        for (String city : cities) {
            System.out.println("  - " + city);
        }
        System.out.println("\n===== 2. Set 练习 =====");
        Set<Integer> numbers = new HashSet<>();
        Integer[] inputs = {1, 2, 3, 2, 4, 5, 6, 4, 7, 8};
        for (Integer n : inputs) {
            boolean added = numbers.add(n);
            System.out.println("尝试加入 " + n + " -> " + (added ? "成功" : "失败（重复元素）"));
        }
        System.out.println("最终 Set 中的元素（无序、不重复）：" + numbers);
        System.out.println("期望加入 10 次，实际 Set 大小 = " + numbers.size()
                + "，重复元素被自动过滤");

        System.out.println("\n===== 3. Map 练习 =====");
        Map<String, Integer> nameAge = new HashMap<>();
        nameAge.put("张三", 25);
        nameAge.put("李四", 30);
        nameAge.put("王五", 28);
        nameAge.put("赵六", 35);

        System.out.println("方式一：entrySet 遍历");
        for (Entry<String, Integer> entry : nameAge.entrySet()) {
            System.out.println("  " + entry.getKey() + " -> " + entry.getValue() + " 岁");
        }

        System.out.println("方式二：keySet 遍历");
        for (String name : nameAge.keySet()) {
            System.out.println("  " + name + " -> " + nameAge.get(name) + " 岁");
        }

        System.out.println("\n===== 4. Collections.sort 练习 =====");
        List<Integer> toSort = new ArrayList<>(numbers);
        Collections.sort(toSort);
        System.out.println("排序前 Set 转出的 List 顺序：" + new ArrayL
ist<>(numbers));
        System.out.println("排序后：" + toSort);

        Collections.sort(cities);
        System.out.println("城市按字典序排序：" + cities);
    }
}