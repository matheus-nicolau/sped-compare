package sped.compare.app;

import sped.compare.compare.InvoicePair;
import sped.compare.domain.Operation;
import sped.compare.domain.ReportFile;
import sped.compare.domain.SpedFile;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public record Session(SpedFile sped, List<ReportFile> reports, List<InvoicePair> pairs) {

    public Set<Operation> comparedOperations() {
        Set<Operation> operations = EnumSet.noneOf(Operation.class);
        reports.forEach(report -> operations.add(report.operation()));
        return operations;
    }
}
