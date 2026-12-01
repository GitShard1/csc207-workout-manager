package use_case.plan_sharing;

import java.util.UUID;

public record CopySharedPlanInputData(String code, String revision, UUID requestId) { }
