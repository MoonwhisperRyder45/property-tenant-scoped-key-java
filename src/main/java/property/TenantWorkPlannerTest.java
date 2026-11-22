package property;

import java.util.List;

public final class TenantWorkPlannerTest {
    public static void main(String[] args) {
        var items = new TenantWorkPlanner().plan(
                List.of(new TenantWorkPlanner.MaintenanceRequest("Urgent leak", true)),
                List.of(),
                List.of(new TenantWorkPlanner.InspectionReminder("Lift check", 14)));
        require(items.get(0).state().equals("ACTION_REQUIRED"), "urgent request must be actionable");
        require(items.get(1).state().equals("PLANNED"), "distant inspection must remain planned");
        System.out.println("TenantWorkPlannerTest passed");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
