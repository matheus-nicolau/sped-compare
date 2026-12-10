package sped.compare;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import sped.compare.compare.Comparison;
import sped.compare.compare.MissingInvoicesComparison;
import sped.compare.compare.CfopComparison;
import sped.compare.compare.IcmsComparison;
import sped.compare.compare.TotalAmountComparison;
import sped.compare.compare.Reconciler;
import sped.compare.compare.InvoicePair;
import sped.compare.compare.ComparisonStatus;
import sped.compare.domain.Operation;
import sped.compare.domain.ReportFile;
import sped.compare.domain.SpedFile;
import sped.compare.parser.sped.SpedParser;
import sped.compare.parser.xls.XlsReportParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class RealFilesRegressionTest {

    private static SpedFile sped;
    private static ReportFile inbound;
    private static ReportFile outbound;
    private static List<InvoicePair> pairs;

    @BeforeAll
    static void load() throws IOException {
        String folder = System.getProperty("sped.fixtures", "");
        assumeTrue(!folder.isBlank() && Files.isDirectory(Path.of(folder)),
                "Defina -Dsped.fixtures=<pasta com os arquivos reais> para rodar a regressão");
        Path dir = Path.of(folder);
        Path spedFile;
        try (var files = Files.list(dir)) {
            spedFile = files.filter(p -> p.getFileName().toString().startsWith("SpedEFD"))
                    .findFirst().orElseThrow();
        }
        sped = new SpedParser().read(spedFile);
        XlsReportParser parser = new XlsReportParser();
        inbound = parser.read(dir.resolve("Entradas.xls"), Operation.INBOUND, sped::inPeriod);
        outbound = parser.read(dir.resolve("Saídas.xls"), Operation.OUTBOUND, sped::inPeriod);
        pairs = new Reconciler().reconcile(sped, inbound, outbound);
    }

    @Test
    void countsSpedInvoices() {
        assertEquals(40, sped.invoices(Operation.INBOUND).size());
        assertEquals(196, sped.invoices(Operation.OUTBOUND).size());
        assertEquals(6, sped.invoices().stream().filter(n -> n.cancelled()).count());
    }

    @Test
    void countsReportInvoicesInPeriod() {
        assertEquals(55, inbound.invoices().size());
        assertEquals(196, outbound.invoices().size());
    }

    @Test
    void cfopComparison() {
        assertEquals(Map.of(ComparisonStatus.OK, 40L, ComparisonStatus.MISSING, 15L),
                countByStatus(new CfopComparison(), Operation.INBOUND));
        assertEquals(Map.of(ComparisonStatus.OK, 190L, ComparisonStatus.CANCELLED, 6L),
                countByStatus(new CfopComparison(), Operation.OUTBOUND));
    }

    @Test
    void icmsComparison() {
        assertEquals(40L, countByStatus(new IcmsComparison(), Operation.INBOUND).get(ComparisonStatus.OK));
        assertEquals(190L, countByStatus(new IcmsComparison(), Operation.OUTBOUND).get(ComparisonStatus.OK));
    }

    @Test
    void totalAmountComparison() {
        assertEquals(40L, countByStatus(new TotalAmountComparison(), Operation.INBOUND).get(ComparisonStatus.OK));
        assertEquals(190L, countByStatus(new TotalAmountComparison(), Operation.OUTBOUND).get(ComparisonStatus.OK));
    }

    @Test
    void missingComparison() {
        Map<ComparisonStatus, Long> inboundPair = countByStatus(new MissingInvoicesComparison(), Operation.INBOUND);
        assertEquals(15L, inboundPair.get(ComparisonStatus.MISSING));
        assertEquals(null, countByStatus(new MissingInvoicesComparison(), Operation.OUTBOUND).get(ComparisonStatus.MISSING));
    }

    private static Map<ComparisonStatus, Long> countByStatus(Comparison comparison, Operation operation) {
        Map<ComparisonStatus, Long> count = new EnumMap<>(ComparisonStatus.class);
        pairs.stream().filter(p -> p.operation() == operation)
                .forEach(p -> count.merge(comparison.status(p), 1L, Long::sum));
        return count;
    }

    @Test
    void comparesOnlyInboundWhenOnlyInboundReportIsLoaded() {
        List<InvoicePair> inboundOnly = new Reconciler().reconcile(sped, inbound);
        assertEquals(55, inboundOnly.size());
        assertTrue(inboundOnly.stream().allMatch(p -> p.operation() == Operation.INBOUND));
    }

    @Test
    void comparesOnlyOutboundWhenOnlyOutboundReportIsLoaded() {
        List<InvoicePair> outboundOnly = new Reconciler().reconcile(sped, outbound);
        assertEquals(196, outboundOnly.size());
        assertTrue(outboundOnly.stream().allMatch(p -> p.operation() == Operation.OUTBOUND));
    }
}
