package sped.compare.parser;

import org.junit.jupiter.api.Test;
import sped.compare.domain.Invoice;
import sped.compare.domain.Operation;
import sped.compare.domain.SpedFile;
import sped.compare.parser.sped.SpedParser;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpedParserTest {

    private static final String SPED = String.join("\r\n",
            "|0000|020|0|01092026|30092026|EMPRESA TESTE LTDA|11222333000181||PR|1234567890|4106902|||A|0|",
            "|0150|FOR1|FORNECEDOR UM|1058|99888777000166||123|4106902||RUA A|1||CENTRO|",
            "|0200|P1|PRODUTO UM||||UN|00||||",
            "|0450|1|INFO PADRAO|",
            "|0460|9|OBS PADRAO|",
            "|C001|0|",
            "|C100|0|1|FOR1|55|00|001|0001234|CHAVE1|05092026|06092026|1100,50|0|0|0|1100,50|0|0|0|0|1000|120,00|0|0|0|0|0|0|0|",
            "|C110|1|COMPLEMENTO|",
            "|C170|1|P1||10|UN|1000|0|0|000|1102|100|1000|12|120|0|0|0||||0|0|0||0|0|0|0|0||0|0|0|0|0||0|",
            "|C190|000|1102|12|1000|1000|120|0|0|0|0||",
            "|C190|060|1403|0|100,50|0|0|0|0|0|0||",
            "|C195|9||",
            "|C100|1|0||55|02|001|0000077|CHAVE2||||||||||||||||||||||",
            "|C990|10|",
            "|D001|0|",
            "|D100|0|1|FOR1|57|00|001||555|CHAVE3|10092026|10092026|0||300|0|0|300|300|36|0||452|4106902|4106902|",
            "|D190|000|1353|12|300|300|36|0||",
            "|D990|4|",
            "|9999|20|",
            "\u0000\u0001ASSINATURA|C100|LIXO BINARIO");

    private final SpedParser parser = new SpedParser();

    @Test
    void readsPeriodAndCompany() throws IOException {
        SpedFile sped = parser.readText(SPED);
        assertEquals("EMPRESA TESTE LTDA", sped.company());
        assertEquals(LocalDate.of(2026, 9, 1), sped.startDate());
        assertEquals(LocalDate.of(2026, 9, 30), sped.endDate());
    }

    @Test
    void stopsAtRecord9999() throws IOException {
        assertEquals(3, parser.readText(SPED).invoices().size());
    }

    @Test
    void buildsC100InvoiceWithChildren() throws IOException {
        Invoice invoice = parser.readText(SPED).invoices().getFirst();
        assertEquals(Operation.INBOUND, invoice.operation());
        assertEquals("0001234", invoice.number());
        assertEquals("FORNECEDOR UM", invoice.participantName());
        assertEquals("99888777000166", invoice.participantDocument());
        assertEquals(new BigDecimal("1100.50"), invoice.documentAmount());
        assertEquals(new BigDecimal("120.00"), invoice.icmsAmount());
        assertEquals(Set.of("1102", "1403"), invoice.cfops());
        assertEquals("PRODUTO UM", invoice.items().getFirst().description());
        assertEquals("INFO PADRAO - COMPLEMENTO", invoice.additionalInfo().getFirst());
        assertEquals("OBS PADRAO", invoice.observations().getFirst());
        assertEquals(6, invoice.originalLines().size());
        assertFalse(invoice.cancelled());
    }

    @Test
    void identifiesCancelledInvoice() throws IOException {
        Invoice cancelled = parser.readText(SPED).invoices().get(1);
        assertEquals(Operation.OUTBOUND, cancelled.operation());
        assertTrue(cancelled.cancelled());
        assertTrue(cancelled.cfops().isEmpty());
        assertEquals(BigDecimal.ZERO, cancelled.documentAmount());
    }

    @Test
    void buildsCteD100() throws IOException {
        Invoice cte = parser.readText(SPED).invoices().get(2);
        assertEquals("D100", cte.recordType());
        assertEquals("555", cte.number());
        assertEquals(new BigDecimal("300"), cte.documentAmount());
        assertEquals(new BigDecimal("36"), cte.icmsAmount());
        assertEquals(Set.of("1353"), cte.cfops());
    }

    @Test
    void rejectsFileWithoutRecord0000() {
        assertThrows(IOException.class, () -> parser.readText("qualquer coisa\n|C100|0|"));
    }
}
