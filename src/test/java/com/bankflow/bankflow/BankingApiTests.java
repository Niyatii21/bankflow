package com.bankflow.bankflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.http.MediaType;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BankingApiTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    private ResultActions postJson(String path, String body) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
    @Test void customerAccountAndMoneyApiWorkflow() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        String body = "{\"fullName\":\"Aarav Sharma\",\"email\":\"" + email + "\",\"phone\":\"9876543210\"}";
        var customer = postJson("/api/customers", body).andExpect(status().isCreated())
                .andExpect(header().exists("Location")).andReturn();
        long customerId = json.readTree(customer.getResponse().getContentAsString()).get("id").asLong();
        postJson("/api/customers", body.replace(email, email.toUpperCase())).andExpect(status().isConflict());
        var account = postJson("/api/accounts", "{\"customerId\":" + customerId + ",\"accountType\":\"SAVINGS\"}")
                .andExpect(status().isCreated()).andReturn();
        long id = json.readTree(account.getResponse().getContentAsString()).get("id").asLong();
        postJson("/api/accounts/" + id + "/deposits", "{\"amount\":100.25}")
                .andExpect(status().isCreated()).andExpect(jsonPath("targetBalanceAfter").value(100.25));
        postJson("/api/accounts/" + id + "/withdrawals", "{\"amount\":101}")
                .andExpect(status().isConflict()).andExpect(jsonPath("message").value("Insufficient funds"));
        mvc.perform(get("/api/accounts/" + id + "/balance")).andExpect(status().isOk())
                .andExpect(jsonPath("balance").value(100.25)).andExpect(jsonPath("currency").value("INR"));
        mvc.perform(get("/api/accounts/" + id + "/transactions?size=1")).andExpect(status().isOk())
                .andExpect(jsonPath("totalElements").value(1)).andExpect(jsonPath("content[0].type").value("DEPOSIT"));
        mvc.perform(get("/api/customers/" + customerId + "/accounts")).andExpect(status().isOk())
                .andExpect(jsonPath("totalElements").value(1));
        mvc.perform(delete("/api/customers/" + customerId)).andExpect(status().isConflict());
        mvc.perform(get("/api/accounts/" + id + "/transactions?size=101")).andExpect(status().isBadRequest());
    }
    @Test void invalidJsonAmountsAndIdentifiersReturnUsefulErrors() throws Exception {
        postJson("/api/customers", "{\"fullName\":\"\",\"email\":\"invalid\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("fieldErrors.email").exists());
        for (String amount : new String[]{"0", "-10", "1.001", "null"}) {
            postJson("/api/accounts/1/deposits", "{\"amount\":" + amount + "}")
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("fieldErrors.amount").exists());
        }
        postJson("/api/accounts", "{\"customerId\":1,\"accountType\":\"INVALID\"}").andExpect(status().isBadRequest());
        postJson("/api/accounts/1/deposits", "{\"amount\":1,\"balance\":999}").andExpect(status().isBadRequest());
        postJson("/api/transfers", "{}").andExpect(status().isBadRequest());
        postJson("/api/accounts", "{").andExpect(status().isBadRequest());
        mvc.perform(get("/api/accounts/not-a-number")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/accounts/9223372036854775807")).andExpect(status().isNotFound());
    }
}
