package com.scoreverse.commerce;

import static org.assertj.core.api.Assertions.assertThat;

import com.scoreverse.commerce.infrastructure.vnpay.VnPaySignatureService;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class VnPaySignatureServiceTest {

    @Test
    void signAndVerifyRoundTrip() {
        VnPaySignatureService service = new VnPaySignatureService();
        Map<String, String> params = new TreeMap<>();
        params.put("vnp_Amount", "10000000");
        params.put("vnp_Command", "pay");
        params.put("vnp_TxnRef", "SV20260101120000ABC123");
        String secret = "SCOREVERSE_TEST_HASH_SECRET_32CHARS_MIN";
        String hash = service.sign(params, secret);
        params.put("vnp_SecureHash", hash);
        assertThat(service.verify(params, hash, secret)).isTrue();
    }
}
