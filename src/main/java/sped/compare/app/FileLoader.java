package sped.compare.app;

import sped.compare.compare.Reconciler;
import sped.compare.domain.Operation;
import sped.compare.domain.ReportFile;
import sped.compare.domain.SpedFile;
import sped.compare.parser.sped.SpedParser;
import sped.compare.parser.xls.XlsReportParser;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public final class FileLoader {

    private final SpedParser spedParser = new SpedParser();
    private final XlsReportParser reportParser = new XlsReportParser();
    private final Reconciler reconciler = new Reconciler();

    public Session load(Path sped, Optional<Path> inbound, Optional<Path> outbound, Consumer<String> step)
            throws IOException {
        if (inbound.isEmpty() && outbound.isEmpty()) {
            throw new IOException("Selecione ao menos um relatório: entradas ou saídas.");
        }
        step.accept("Lendo SPED Fiscal...");
        SpedFile spedFile = spedParser.read(sped);

        List<ReportFile> reports = new ArrayList<>();
        if (inbound.isPresent()) {
            step.accept("Lendo relatório de entradas...");
            reports.add(readReport(inbound.get(), Operation.INBOUND, spedFile));
        }
        if (outbound.isPresent()) {
            step.accept("Lendo relatório de saídas...");
            reports.add(readReport(outbound.get(), Operation.OUTBOUND, spedFile));
        }

        step.accept("Conciliando notas...");
        return new Session(spedFile, List.copyOf(reports), reconciler.reconcile(spedFile, reports));
    }

    private ReportFile readReport(Path file, Operation operation, SpedFile sped) throws IOException {
        try {
            return reportParser.read(file, operation, sped::inPeriod);
        } catch (IllegalArgumentException e) {
            throw new IOException(file.getFileName() + ": " + e.getMessage(), e);
        }
    }
}
