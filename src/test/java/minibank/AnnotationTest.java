package minibank;

import bank.application.BankService;
import bank.application.TransferService;
import bank.domain.AccountNumber;
import bank.domain.Audited;
import bank.domain.RequiresRole;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

class AnnotationTest {

    @Test
    void transferServiceIsAudited() {
        assertTrue(TransferService.class.isAnnotationPresent(Audited.class));
    }

    @Test
    void closeAccountRequiresAdminRole() throws Exception {
        Method method = BankService.class.getMethod("closeAccount", AccountNumber.class);
        RequiresRole role = method.getAnnotation(RequiresRole.class);
        assertNotNull(role);
        assertEquals("ADMIN", role.value());
    }
}