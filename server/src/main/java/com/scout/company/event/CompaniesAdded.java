package com.scout.company.event;

import java.util.List;
import java.util.UUID;

public record CompaniesAdded(List<UUID> companyIds) {
}
