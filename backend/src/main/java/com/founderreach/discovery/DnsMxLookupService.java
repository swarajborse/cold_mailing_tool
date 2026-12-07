package com.founderreach.discovery;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.naming.NamingEnumeration;
import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.InitialDirContext;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;

@Service
public class DnsMxLookupService {

    private static final Logger log = LoggerFactory.getLogger(DnsMxLookupService.class);

    public record DnsCheckResult(
            boolean domainResolved,
            boolean mxFound,
            List<String> mxRecords,
            String errorNote
    ) {
    }

    public DnsCheckResult lookupDomain(String domain) {
        if (domain == null || domain.isBlank()) {
            return new DnsCheckResult(false, false, List.of(), "No domain configured");
        }

        Hashtable<String, String> env = new Hashtable<>();
        env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
        env.put("com.sun.jndi.dns.timeout.initial", "2000");
        env.put("com.sun.jndi.dns.timeout.retries", "1");

        List<String> mxRecords = new ArrayList<>();
        boolean aRecordFound = false;

        try {
            InitialDirContext dirContext = new InitialDirContext(env);
            try {
                Attributes mxAttrs = dirContext.getAttributes(domain, new String[]{"MX"});
                Attribute mxAttr = mxAttrs.get("MX");
                if (mxAttr != null) {
                    NamingEnumeration<?> all = mxAttr.getAll();
                    while (all.hasMore()) {
                        Object val = all.next();
                        if (val != null) {
                            mxRecords.add(val.toString().trim());
                        }
                    }
                }
            } catch (NamingException ex) {
                log.debug("No MX record returned for {}: {}", domain, ex.getMessage());
            }

            try {
                Attributes aAttrs = dirContext.getAttributes(domain, new String[]{"A"});
                Attribute aAttr = aAttrs.get("A");
                aRecordFound = aAttr != null && aAttr.size() > 0;
            } catch (NamingException ex) {
                log.debug("No A record returned for {}: {}", domain, ex.getMessage());
            } finally {
                dirContext.close();
            }

            boolean domainResolved = aRecordFound || !mxRecords.isEmpty();
            return new DnsCheckResult(domainResolved, !mxRecords.isEmpty(), mxRecords, null);
        } catch (Exception ex) {
            log.warn("DNS lookup failed for {}: {}", domain, ex.getMessage());
            return new DnsCheckResult(false, false, List.of(), "DNS lookup unavailable: " + ex.getMessage());
        }
    }
}
