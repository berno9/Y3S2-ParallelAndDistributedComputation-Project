package security;

import java.io.FileOutputStream;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
/**
 * Utility class to generate self-signed SSL certificates for the chat server
 * This is for development/testing purposes only. In production, use certificates from a trusted CA.
 */
public class SSLCertificateGenerator {
    private static final String KEYSTORE_TYPE = "JKS";
    private static final String KEY_ALGORITHM = "RSA";
    private static final int KEY_SIZE = 2048;
    private static final String SIGNATURE_ALGORITHM = "SHA256withRSA";
    private static final int VALIDITY_DAYS = 365;

    public static void main(String[] args) {
        if (args.length < 2) {
            System.out.println("Usage: java SSLCertificateGenerator <keystore-path> <password>");
            System.out.println("Example: java SSLCertificateGenerator server.jks chatserver123");
            return;
        }

        String keystorePath = args[0];
        String password = args[1];

        try {
            generateKeyStore(keystorePath, password);
            System.out.println("SSL keystore generated successfully: " + keystorePath);
            System.out.println("Password: " + password);
            System.out.println("Alias: chatserver");
        } catch (Exception e) {
            System.err.println("Error generating SSL keystore: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Generate a keystore with a self-signed certificate
     */
    public static void generateKeyStore(String keystorePath, String password) throws Exception {
        // Generate key pair
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance(KEY_ALGORITHM);
        keyPairGenerator.initialize(KEY_SIZE);
        KeyPair keyPair = keyPairGenerator.generateKeyPair();

        // Create self-signed certificate
        X509Certificate certificate = createSelfSignedCertificate(keyPair);

        // Create keystore
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_TYPE);
        keyStore.load(null, null);

        // Add private key and certificate to keystore
        X509Certificate[] certChain = {certificate};
        keyStore.setKeyEntry("chatserver", keyPair.getPrivate(), password.toCharArray(), certChain);

        // Save keystore to file
        try (FileOutputStream fos = new FileOutputStream(keystorePath)) {
            keyStore.store(fos, password.toCharArray());
        }
    }

    /**
     * Create a self-signed X.509 certificate
     */
    private static X509Certificate createSelfSignedCertificate(KeyPair keyPair) throws Exception {
        // This is a simplified implementation
        // In a real production environment, you would use a proper certificate generation library
        // like Bouncy Castle or obtain certificates from a trusted Certificate Authority

        // For this example, we'll create a basic certificate manually
        // Note: This requires additional certificate creation logic that would typically
        // use libraries like Bouncy Castle. For simplicity, I'll provide the structure.

        throw new UnsupportedOperationException(
                "Self-signed certificate generation requires additional libraries like Bouncy Castle. " +
                        "Please either:\n" +
                        "1. Add Bouncy Castle dependency and implement full certificate generation\n" +
                        "2. Use keytool command: keytool -genkeypair -alias chatserver -keyalg RSA -keysize 2048 " +
                        "-validity 365 -keystore server.jks -storepass your_password -keypass your_password " +
                        "-dname \"CN=localhost, OU=ChatServer, O=YourOrg, L=YourCity, ST=YourState, C=US\""
        );
    }

    /**
     * Alternative method using keytool command
     */
    public static void generateKeystoreWithKeytool(String keystorePath, String password) {
        String[] command = {
                "keytool", "-genkeypair",
                "-alias", "chatserver",
                "-keyalg", "RSA",
                "-keysize", "2048",
                "-validity", "365",
                "-keystore", keystorePath,
                "-storepass", password,
                "-keypass", password,
                "-dname", "CN=localhost, OU=ChatServer, O=YourOrg, L=YourCity, ST=YourState, C=US"
        };

        try {
            ProcessBuilder pb = new ProcessBuilder(command);
            Process process = pb.start();
            int exitCode = process.waitFor();

            if (exitCode == 0) {
                System.out.println("Keystore generated successfully using keytool");
            } else {
                System.err.println("Failed to generate keystore using keytool. Exit code: " + exitCode);
            }
        } catch (Exception e) {
            System.err.println("Error running keytool: " + e.getMessage());
        }
    }
}