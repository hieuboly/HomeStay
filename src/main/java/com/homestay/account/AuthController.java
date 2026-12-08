package com.homestay.account;

import com.homestay.shared.BusinessException;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
class AuthController {

    private final AccountService accountService;

    private final boolean googleEnabled;

    public AuthController(AccountService accountService,
                          @Value("${app.google.client-id:}") String googleClientId) {
        this.accountService = accountService;
        this.googleEnabled = !googleClientId.isBlank();
    }

    @org.springframework.web.bind.annotation.ModelAttribute("googleEnabled")
    public boolean googleEnabled() {
        return googleEnabled;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerForm() {
        return "register";
    }

    @org.springframework.web.bind.annotation.ModelAttribute("registrationRequest")
    public RegistrationRequest registrationRequest() {
        return new RegistrationRequest();
    }

    @PostMapping("/register")
    public String register(@Valid @org.springframework.web.bind.annotation.ModelAttribute("registrationRequest") RegistrationRequest request,
                           BindingResult bindingResult,
                           Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("errorMessage", bindingResult.getAllErrors().getFirst().getDefaultMessage());
            return "register";
        }
        try {
            accountService.register(request);
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "register";
        }
        return "redirect:/login?registered";
    }
}
