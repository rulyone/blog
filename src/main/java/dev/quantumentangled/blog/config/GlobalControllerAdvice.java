package dev.quantumentangled.blog.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@ControllerAdvice
public class GlobalControllerAdvice {
    
    @Autowired
    private UmamiConfig.UmamiProperties umamiProperties;
    
    @ModelAttribute("umamiEnabled")
    public boolean umamiEnabled() {
        return umamiProperties.isEnabled();
    }
    
    @ModelAttribute("umamiScriptUrl")
    public String umamiScriptUrl() {
        return umamiProperties.getScriptUrl();
    }
    
    @ModelAttribute("umamiWebsiteId")
    public String umamiWebsiteId() {
        return umamiProperties.getWebsiteId();
    }

    /** The site's public address without a trailing slash, e.g. https://quantumentangled.dev. */
    @ModelAttribute("siteUrl")
    public String siteUrl() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
    }

    /** The public address of the page being served, without its query string. */
    @ModelAttribute("pageUrl")
    public String pageUrl() {
        return ServletUriComponentsBuilder.fromCurrentRequestUri().build().toUriString();
    }
}
