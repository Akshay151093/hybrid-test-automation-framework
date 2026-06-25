package framework.DataManager.reader;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PropertyFileReader {

    private static final Logger log = LoggerFactory.getLogger(PropertyFileReader.class);

    private static PropertyFileReader instance;
    private final Properties properties;

    public static PropertyFileReader getInstance() {
        if (instance == null) {
            try {
                instance = new PropertyFileReader();
            } catch (FileNotFoundException e) {
                throw new RuntimeException(e);
            }
        }
        return instance;
    }

    public PropertyFileReader() throws FileNotFoundException {

        properties = new Properties();

        try (InputStream reader = getClass().getClassLoader()
                .getResourceAsStream("configurations/application.properties")) {

            if (reader == null) {
                log.debug("Config | FAIL | classpath resource=configurations/application.properties");
                throw new FileNotFoundException("application.properties not found in classpath.");
            }

            properties.load(reader);
            log.debug("Config | SUCCESS | load | classpath resource=configurations/application.properties");

        } catch (IOException e) {
            log.debug("Config | FAIL | load | {}", e.getClass().getSimpleName());
            throw new RuntimeException("Failed to load properties file", e);
        }
    }

    private String getProperty(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isEmpty()) {
            log.debug("Config | FAIL | key={} not found", key);
            throw new RuntimeException(key + " not specified in application.properties");
        }
        log.debug("getProperty | SUCCESS | key={} | gotValue={}", key, value);
        return value;
    }

    public Properties getProperties() {
        return properties;
    }

    public String getTestDataFile() {
        return getProperty("file_TestData");
    }

    public String getTestDataPath() {
        return getProperty("file_TestPath");
    }

    public long getImplicitlyWait() {
        return Long.parseLong(getProperty("implicitlyWait"));
    }

    public String getApplicationUrl() {
        return getProperty("url");
    }

    public String getBackEndDataURL() {
        return getProperty("backEndDataURL");
    }

    public String getTestPageURL() {
        return getProperty("testPageURL");
    }

    public String getUserName() {
        return getProperty("userName");
    }

    public String getSessionId() {
        String sessionId = System.getProperty("sessionId");
        if (sessionId != null && !sessionId.isEmpty()) {
            log.debug("getSessionId | SUCCESS | key=sessionId source=systemProperty | gotSessionIdLength={}",
                    sessionId.length());
            return sessionId;
        }
        sessionId = properties.getProperty("sessionId");
        if (sessionId != null && !sessionId.isEmpty()) {
            log.debug("getSessionId | SUCCESS | key=sessionId source=application.properties | gotSessionIdLength={}",
                    sessionId.length());
            return sessionId;
        }
        log.debug("getSessionId | FAIL | key=sessionId not found");
        throw new RuntimeException("sessionId property not found. Cannot proceed with MFA bypass.");
    }

    public String getPassword() {
        String staticPassword = properties.getProperty("password");
        if (staticPassword != null && !staticPassword.isEmpty()) {
            log.debug("getPassword | FAIL | deprecated password property | use getSessionId()");
        }
        throw new RuntimeException(
                "PASSWORD IS DEPRECATED. Use getSessionId() for authentication."
        );
    }
}
