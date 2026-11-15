package minibank;

import bank.application.AnnotationInspector;
import bank.application.BankService;
import bank.application.TransferService;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;

class AnnotationInspectorTest {

    @Test
    void inspectPrintsClassAuditMethodsAndRoles() {
        PrintStream original = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        System.setOut(new PrintStream(out));
        try {
            AnnotationInspector inspector = new AnnotationInspector();
            inspector.inspect(TransferService.class);
            inspector.inspect(BankService.class);
        } finally {
            System.setOut(original);
        }

        String text = out.toString();
        assertTrue(text.contains("bank.application.TransferService"));
        assertTrue(text.contains("Audited: true"));
        assertTrue(text.contains("bank.application.BankService"));
        assertTrue(text.contains("Method: closeAccount"));
        assertTrue(text.contains("closeAccount -> ADMIN"));
    }
}