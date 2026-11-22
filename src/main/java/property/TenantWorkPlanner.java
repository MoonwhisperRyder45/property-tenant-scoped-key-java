package property;

import java.util.List;

public final class TenantWorkPlanner {
    public record MaintenanceRequest(String title, boolean urgent) {}
    public record TenantDocument(String name) {}
    public record InspectionReminder(String title, int daysUntilDue) {}
    public record WorkItem(String title, String state) {}

    public List<WorkItem> plan(List<MaintenanceRequest> requests, List<TenantDocument> documents,
                               List<InspectionReminder> reminders) {
        var result = new java.util.ArrayList<WorkItem>();
        for (var request : requests) result.add(new WorkItem(request.title(), request.urgent() ? "ACTION_REQUIRED" : "QUEUED"));
        for (var document : documents) result.add(new WorkItem("Document: " + document.name(), "AVAILABLE"));
        for (var reminder : reminders) result.add(new WorkItem(reminder.title(), reminder.daysUntilDue() <= 7 ? "SCHEDULED" : "PLANNED"));
        return result;
    }
}
