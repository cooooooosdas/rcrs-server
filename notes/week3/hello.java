public class HelloWorld {

    public static void main(String[] args) {
        int teamSize = 5;
        double maxExtinguishDistance = 10.5;
        boolean isFireDetected = true;

        if (isFireDetected) {
            System.out.println("检测到火情，准备派遣消防队！");
        } else {
            System.out.println("无火情，保持待命状态。");
        }

        System.out.println("开始分配任务给队员：");
        for (int i = 1; i <= teamSize; i++) {
            System.out.println("已分配任务给消防队员 " + i);
        }
        String report = generateReport(teamSize, maxExtinguishDistance);
        System.out.println(report);
    }

    public static String generateReport(int size, double distance) {
        return "报告：队伍人数 " + size + " 人，最大灭火距离 " + distance + " 米。";
    }
}