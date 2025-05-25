package security;

import javax.net.ssl.*;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;

/**
 * Manages SSL/TLS context for secure communications
 */
public class SSLContextManager {
    private static SSLContext sslContext;
    private static TrustManager[] trustAllCerts;

    static {
        // Create a trust manager that accepts all certificates (for development only)
        trustAllCerts = new TrustManager[] {
                new X509TrustManager() {
                    public X509Certificate[] getAcceptedIssuers() {
                        return null;
                    }

                    public void checkClientTrusted(X509Certificate[] certs, String authType) {
                        // Accept all client certificates (for development)
                    }

                    public void checkServerTrusted(X509Certificate[] certs, String authType) {
                        // Accept all server certificates (for development)
                        // In production, proper certificate validation should be implemented
                    }
                }
        };
    }

    /**
     * Initialize SSL context for server
     */
    public static void initialize(String keystorePath, String keystorePassword) throws Exception {
        // Load keystore
        KeyStore keyStore = KeyStore.getInstance("JKS");
        try (FileInputStream keystoreFile = new FileInputStream(keystorePath)) {
            keyStore.load(keystoreFile, keystorePassword.toCharArray());
        }

        // Initialize key manager factory
        KeyManagerFactory keyManagerFactory = KeyManagerFactory.getInstance(
                KeyManagerFactory.getDefaultAlgorithm());
        keyManagerFactory.init(keyStore, keystorePassword.toCharArray());

        // Initialize trust manager factory (for client certificate validation)
        TrustManagerFactory trustManagerFactory = TrustManagerFactory.getInstance(
                TrustManagerFactory.getDefaultAlgorithm());
        trustManagerFactory.init(keyStore);

        // Create SSL context
        sslContext = SSLContext.getInstance("TLS");
        sslContext.init(
                keyManagerFactory.getKeyManagers(),
                trustManagerFactory.getTrustManagers(),
                new java.security.SecureRandom()
        );
    }

    /**
     * Initialize SSL context for client (with trust-all for development)
     */
    public static void initializeClient() throws Exception {
        sslContext = SSLContext.getInstance("TLS");
        sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
    }

    /**
     * Get server socket factory
     */
    public static SSLServerSocketFactory getServerSocketFactory() {
        if (sslContext == null) {
            throw new IllegalStateException("SSL context not initialized. Call initialize() first.");
        }
        return sslContext.getServerSocketFactory();
    }

    /**
     * Get client socket factory
     */
    public static SSLSocketFactory getClientSocketFactory() {
        if (sslContext == null) {
            throw new IllegalStateException("SSL context not initialized. Call initializeClient() first.");
        }
        return sslContext.getSocketFactory();
    }

    /**
     * Get SSL context
     */
    public static SSLContext getSSLContext() {
        return sslContext;
    }

    /**
     * Create SSL socket for client with proper configuration
     */
    public static SSLSocket createClientSocket(String host, int port) throws IOException {
        if (sslContext == null) {
            throw new IllegalStateException("SSL context not initialized. Call initializeClient() first.");
        }

        SSLSocketFactory factory = sslContext.getSocketFactory();
        SSLSocket socket = (SSLSocket) factory.createSocket(host, port);

        // Configure client socket for security
        configureClientSocket(socket);

        return socket;
    }

    /**
     * Configure SSL client socket with secure settings
     */
    private static void configureClientSocket(SSLSocket socket) {
        // Enable only secure protocols
        String[] supportedProtocols = socket.getSupportedProtocols();
        String[] enabledProtocols = filterSecureProtocols(supportedProtocols);
        socket.setEnabledProtocols(enabledProtocols);

        // Enable only secure cipher suites
        String[] supportedCipherSuites = socket.getSupportedCipherSuites();
        String[] enabledCipherSuites = filterSecureCipherSuites(supportedCipherSuites);
        socket.setEnabledCipherSuites(enabledCipherSuites);
    }

    /**
     * Filter to only secure protocols (TLS 1.2+)
     */
    private static String[] filterSecureProtocols(String[] supportedProtocols) {
        return java.util.Arrays.stream(supportedProtocols)
                .filter(protocol -> protocol.equals("TLSv1.2") || protocol.equals("TLSv1.3"))
                .toArray(String[]::new);
    }

    /**
     * Filter to only secure cipher suites
     */
    private static String[] filterSecureCipherSuites(String[] supportedCipherSuites) {
        return java.util.Arrays.stream(supportedCipherSuites)
                .filter(cipher -> !cipher.contains("NULL") &&
                        !cipher.contains("EXPORT") &&
                        !cipher.contains("DES") &&
                        !cipher.contains("MD5") &&
                        !cipher.contains("PSK") &&
                        !cipher.contains("SRP") &&
                        !cipher.contains("KRB5") &&
                        !cipher.contains("RC4"))
                .toArray(String[]::new);
    }

    /**
     * Print SSL session information for debugging
     */
    public static void printSSLSessionInfo(SSLSocket socket) {
        try {
            SSLSession session = socket.getSession();
            System.out.println("SSL Session Info:");
            System.out.println("  Protocol: " + session.getProtocol());
            System.out.println("  Cipher Suite: " + session.getCipherSuite());
            System.out.println("  Peer Host: " + session.getPeerHost());
            System.out.println("  Peer Port: " + session.getPeerPort());
            //System.out.println("  Session ID: " + javax.xml.bind.DatatypeConverter.printHexBinary(session.getId()));
        } catch (Exception e) {
            System.err.println("Error printing SSL session info: " + e.getMessage());
        }
    }
}