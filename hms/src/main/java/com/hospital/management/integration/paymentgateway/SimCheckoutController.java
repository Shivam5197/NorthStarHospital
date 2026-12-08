package com.hospital.management.integration.paymentgateway;

import com.hospital.management.common.exception.BusinessException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/sim-gateway")
public class SimCheckoutController {
    @GetMapping("/checkout/{reference}")
    public String page(@PathVariable String reference, Model model) {
        SimGatewayApi.Tx tx = SimGatewayApi.STORE.get(reference);
        if (tx == null) {
            throw BusinessException.notFound("This payment session has expired.");
        }
        model.addAttribute("tx", tx);
        return "gateway/checkout";
    }

    @PostMapping("/checkout/{reference}")
    public String decide(@PathVariable String reference, @RequestParam String decision) {
        SimGatewayApi.Tx tx = SimGatewayApi.STORE.get(reference);
        if (tx == null) {
            throw BusinessException.notFound("This payment session has expired.");
        }
        String status = "pay".equals(decision) ? "SUCCESS" : "FAILED";
        SimGatewayApi.STORE.put(reference, new SimGatewayApi.Tx(tx.reference(), tx.invoiceRef(), tx.amount(), status));
        return "redirect:/payments/return?reference=" + reference;
    }
}
