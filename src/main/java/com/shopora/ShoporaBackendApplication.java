package com.shopora;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(exclude = org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration.class)
public class ShoporaBackendApplication {
    public static void main(String[] args) {
        var context = SpringApplication.run(ShoporaBackendApplication.class, args);
        if (context.getEnvironment().acceptsProfiles(org.springframework.core.env.Profiles.of("provision-admin"))
                && context.getEnvironment().getProperty("app.admin.exit-after-provision", Boolean.class, false)) {
            context.close();
        }
    }
}
