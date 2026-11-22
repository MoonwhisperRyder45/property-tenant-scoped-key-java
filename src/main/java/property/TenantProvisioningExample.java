package property;

import java.util.List;

public final class TenantProvisioningExample {
    public static void main(String[] args) throws Exception {
        String tenant = args.length > 1 ? args[1] : "maple-court";
        var work = new TenantWorkPlanner().plan(
                List.of(new TenantWorkPlanner.MaintenanceRequest("Leaking tap in flat 3", true)),
                List.of(new TenantWorkPlanner.TenantDocument("lease.pdf")),
                List.of(new TenantWorkPlanner.InspectionReminder("Boiler inspection", 6)));
        System.out.println("Tenant " + tenant + " has " + work.size() + " planned items.");
        String accountKey = System.getenv("INFRAI_API_KEY");
        if (!"true".equalsIgnoreCase(System.getenv("RUN_INFRAI_REMOTE")) || accountKey == null || accountKey.isBlank()) {
            System.out.println("Set RUN_INFRAI_REMOTE=true and INFRAI_API_KEY to provision the scoped key and its owning user.");
            for (var item : work) System.out.println(item.title() + " -> " + item.state());
            return;
        }
        var infrai = new InfraiClient(accountKey);
        if (args.length < 2 || args[0].isBlank() || tenant.isBlank()) {
            System.out.println("Pass the user email and tenant/run identifier when RUN_INFRAI_REMOTE=true.");
            return;
        }
        var scopedKey = infrai.createScopedKey(tenant);
        System.out.println("Scoped key id: " + scopedKey.id());
        System.out.println("Scoped key returned once; save it now: " + scopedKey.key());
        String userId = new InfraiClient(scopedKey.key()).createUser(args[0], "Maple Court manager", "tenant-" + tenant + "-user");
        System.out.println("User id: " + userId);
        for (var item : work) System.out.println(item.title() + " -> " + item.state());
    }
}
