package com.ivy.kotbilling;

import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private WebView webView;
    private LinearLayout splashScreen;
    private ProgressBar progressBar;
    private TextView loadingText;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        try {
            // Initialize views
            webView = findViewById(R.id.webView);
            splashScreen = findViewById(R.id.splashScreen);
            progressBar = findViewById(R.id.progressBar);
            loadingText = findViewById(R.id.loadingText);
            
            if (webView == null) {
                Log.e(TAG, "WebView is null!");
                Toast.makeText(this, "Error: WebView not found", Toast.LENGTH_LONG).show();
                return;
            }

            // Configure WebView settings
            WebSettings webSettings = webView.getSettings();
            webSettings.setJavaScriptEnabled(true);
            webSettings.setDomStorageEnabled(true);
            webSettings.setDatabaseEnabled(true);
            webSettings.setAllowFileAccess(true);
            webSettings.setAllowContentAccess(true);
            webSettings.setGeolocationEnabled(true);
            webSettings.setLoadWithOverviewMode(true);
            webSettings.setUseWideViewPort(true);
            webSettings.setBuiltInZoomControls(false);
            webSettings.setDisplayZoomControls(false);
            webSettings.setSupportZoom(false);
            webSettings.setCacheMode(WebSettings.LOAD_DEFAULT);
            webSettings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);

            // Add JavaScript interface for printing
            webView.addJavascriptInterface(new WebAppInterface(), "AndroidPrinter");

            // Handle page loading
            webView.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageStarted(WebView view, String url, Bitmap favicon) {
                    super.onPageStarted(view, url, favicon);
                    Log.d(TAG, "Page started loading: " + url);
                    // Show loading text
                    if (loadingText != null) {
                        loadingText.setText("Connecting...");
                    }
                }

                @Override
                public void onPageFinished(WebView view, String url) {
                    super.onPageFinished(view, url);
                    Log.d(TAG, "Page finished loading: " + url);
                    // Inject JavaScript to expose Android printer interface
                    injectPrinterInterface();
                    // Hide splash screen with fade animation
                    hideSplashScreen();
                }

                @Override
                public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                    super.onReceivedError(view, request, error);
                    String errorMsg = "Error: " + error.getDescription() + " (" + error.getErrorCode() + ")";
                    Log.e(TAG, errorMsg);
                    Log.e(TAG, "Failed URL: " + request.getUrl());
                    Toast.makeText(MainActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                }

                @Override
                public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                    return false; // Let WebView handle the URL
                }
            });

            // Handle JavaScript alerts and dialogs
            webView.setWebChromeClient(new WebChromeClient() {
                @Override
                public void onProgressChanged(WebView view, int newProgress) {
                    super.onProgressChanged(view, newProgress);
                    Log.d(TAG, "Loading progress: " + newProgress + "%");
                    // Update loading text based on progress
                    if (loadingText != null) {
                        if (newProgress < 30) {
                            loadingText.setText("Initializing...");
                        } else if (newProgress < 60) {
                            loadingText.setText("Loading content...");
                        } else if (newProgress < 90) {
                            loadingText.setText("Almost ready...");
                        } else {
                            loadingText.setText("Finalizing...");
                        }
                    }
                }
            });

            // Load the web app URL
            String webUrl = getString(R.string.web_app_url);
            Log.d(TAG, "Loading URL: " + webUrl);
            
            if (webUrl == null || webUrl.isEmpty()) {
                Log.e(TAG, "Web URL is null or empty!");
                Toast.makeText(this, "Error: Web URL not configured", Toast.LENGTH_LONG).show();
                return;
            }
            
            webView.loadUrl(webUrl);
        } catch (Exception e) {
            Log.e(TAG, "Error in onCreate", e);
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void injectPrinterInterface() {
        String js = "if (typeof window.androidPrint === 'undefined') {" +
                "  window.androidPrint = function(printerIP, printerPort, data) {" +
                "    if (window.AndroidPrinter) {" +
                "      return window.AndroidPrinter.print(printerIP, printerPort || 9100, data);" +
                "    }" +
                "    return false;" +
                "  };" +
                "}" +
                "if (typeof window.androidPrintReceipt === 'undefined') {" +
                "  window.androidPrintReceipt = function(printerIP, printerPort, content, cut, openCashDrawer) {" +
                "    if (window.AndroidPrinter && window.AndroidPrinter.printReceipt) {" +
                "      return window.AndroidPrinter.printReceipt(printerIP, printerPort || 9100, content, cut || false, openCashDrawer || false);" +
                "    }" +
                "    return false;" +
                "  };" +
                "}" +
                "if (typeof window.androidScanForPrinters === 'undefined') {" +
                "  window.androidScanForPrinters = function() {" +
                "    if (window.AndroidPrinter && window.AndroidPrinter.scanForPrinters) {" +
                "      return window.AndroidPrinter.scanForPrinters();" +
                "    }" +
                "    return null;" +
                "  };" +
                "}";
        webView.evaluateJavascript(js, null);
    }

    private void hideSplashScreen() {
        if (splashScreen != null && splashScreen.getVisibility() == View.VISIBLE) {
            splashScreen.animate()
                    .alpha(0f)
                    .setDuration(500)
                    .setListener(new android.animation.AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(android.animation.Animator animation) {
                            splashScreen.setVisibility(View.GONE);
                            if (webView != null) {
                                webView.setVisibility(View.VISIBLE);
                                webView.animate().alpha(1f).setDuration(300).start();
                            }
                        }
                    })
                    .start();
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            // onBackPressed() is deprecated in API 33+ but still works
            // For API 33+, we'd use OnBackPressedDispatcher, but for compatibility with API 24+, we keep this
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }

    /**
     * JavaScript interface for printing to thermal printers
     */
    public class WebAppInterface {
        @JavascriptInterface
        public boolean print(String printerIP, int printerPort, String data) {
            Log.d(TAG, "Print request: IP=" + printerIP + ", Port=" + printerPort);
            
            if (printerIP == null || printerIP.isEmpty()) {
                Log.e(TAG, "Printer IP is empty");
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Printer IP is required", Toast.LENGTH_SHORT).show());
                return false;
            }

            // Make printerPort effectively final for lambda
            final int finalPrinterPort = (printerPort <= 0) ? 9100 : printerPort;
            final String finalPrinterIP = printerIP;

            try {
                // Convert hex string to byte array if needed
                byte[] printData;
                if (data.startsWith("hex:")) {
                    // Hex encoded data
                    String hexData = data.substring(4);
                    printData = hexStringToByteArray(hexData);
                } else {
                    // Plain text or base64
                    printData = data.getBytes("UTF-8");
                }

                // Make printData final for lambda
                final byte[] finalPrintData = printData;

                // Print on background thread
                new Thread(() -> {
                    try {
                        // Check network connectivity first (using modern API)
                        android.net.ConnectivityManager cm = (android.net.ConnectivityManager) getSystemService(android.content.Context.CONNECTIVITY_SERVICE);
                        boolean isConnected = false;
                        
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                            android.net.Network network = cm.getActiveNetwork();
                            android.net.NetworkCapabilities capabilities = cm.getNetworkCapabilities(network);
                            isConnected = capabilities != null && 
                                (capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ||
                                 capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET));
                        } else {
                            // Fallback for older Android versions
                            android.net.NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
                            isConnected = activeNetwork != null && activeNetwork.isConnected();
                        }
                        
                        if (!isConnected) {
                            runOnUiThread(() -> Toast.makeText(MainActivity.this, "No internet connection. Please connect to Wi-Fi.", Toast.LENGTH_LONG).show());
                            return;
                        }
                        
                        printToPrinter(finalPrinterIP, finalPrinterPort, finalPrintData);
                        runOnUiThread(() -> Toast.makeText(MainActivity.this, "Print successful", Toast.LENGTH_SHORT).show());
                    } catch (IOException e) {
                        Log.e(TAG, "Print error", e);
                        String errorMsg = e.getMessage();
                        if (errorMsg == null || errorMsg.isEmpty()) {
                            errorMsg = "Failed to connect to printer. Check printer IP and Wi-Fi connection.";
                        }
                        final String finalErrorMsg = errorMsg;
                        runOnUiThread(() -> Toast.makeText(MainActivity.this, finalErrorMsg, Toast.LENGTH_LONG).show());
                    } catch (Exception e) {
                        Log.e(TAG, "Print error", e);
                        runOnUiThread(() -> Toast.makeText(MainActivity.this, "Print failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
                    }
                }).start();

                return true;
            } catch (Exception e) {
                Log.e(TAG, "Error processing print data", e);
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                return false;
            }
        }

        private void printToPrinter(String ip, int port, byte[] data) throws IOException {
            Socket socket = null;
            OutputStream outputStream = null;
            
            try {
                Log.d(TAG, "Connecting to printer: " + ip + ":" + port);
                
                // Create socket with connection timeout
                socket = new Socket();
                socket.connect(new java.net.InetSocketAddress(ip, port), 5000); // 5 second connection timeout
                socket.setSoTimeout(5000); // 5 second read timeout
                
                Log.d(TAG, "Connected successfully to " + ip + ":" + port);
                
                outputStream = socket.getOutputStream();
                outputStream.write(data);
                outputStream.flush();
                
                Log.d(TAG, "Data sent successfully (" + data.length + " bytes)");
            } catch (java.net.UnknownHostException e) {
                Log.e(TAG, "Unknown host: " + ip, e);
                throw new IOException("Cannot resolve printer IP address: " + ip + ". Check if IP is correct.", e);
            } catch (java.net.ConnectException e) {
                Log.e(TAG, "Connection refused to " + ip + ":" + port, e);
                throw new IOException("Cannot connect to printer at " + ip + ":" + port + ". Check: 1) Printer is powered on, 2) Printer is on same Wi-Fi network, 3) Port " + port + " is correct.", e);
            } catch (java.net.SocketTimeoutException e) {
                Log.e(TAG, "Connection timeout to " + ip + ":" + port, e);
                throw new IOException("Connection timeout to printer at " + ip + ":" + port + ". Printer may be offline or unreachable.", e);
            } catch (java.net.NoRouteToHostException e) {
                Log.e(TAG, "No route to host: " + ip, e);
                throw new IOException("Cannot reach printer at " + ip + ". Check: 1) Printer and tablet are on same Wi-Fi network, 2) Printer IP address is correct.", e);
            } finally {
                if (outputStream != null) {
                    try {
                        outputStream.close();
                    } catch (IOException e) {
                        Log.e(TAG, "Error closing output stream", e);
                    }
                }
                if (socket != null) {
                    try {
                        socket.close();
                    } catch (IOException e) {
                        Log.e(TAG, "Error closing socket", e);
                    }
                }
            }
        }

        @JavascriptInterface
        public boolean printReceipt(String printerIP, int printerPort, String content, boolean cut, boolean openCashDrawer) {
            // High-level receipt printing - formats content as ESC/POS automatically
            Log.d(TAG, "PrintReceipt request: IP=" + printerIP + ", Port=" + printerPort + ", Cut=" + cut + ", Drawer=" + openCashDrawer);
            
            if (printerIP == null || printerIP.isEmpty()) {
                Log.e(TAG, "Printer IP is empty");
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Printer IP is required", Toast.LENGTH_SHORT).show());
                return false;
            }

            final int finalPrinterPort = (printerPort <= 0) ? 9100 : printerPort;
            final String finalPrinterIP = printerIP;

            try {
                // Build ESC/POS commands
                StringBuilder escpos = new StringBuilder();
                escpos.append("\u001B@"); // Initialize printer
                escpos.append("\u001Ba\u0001"); // Center align
                escpos.append(content);
                escpos.append("\u001Ba\u0000"); // Left align
                escpos.append("\n\n");
                
                if (openCashDrawer) {
                    escpos.append("\u001Bp\u0000\u0019\u00FF"); // Open cash drawer
                }
                
                if (cut) {
                    escpos.append("\u001DV\u0041\u0003"); // Cut paper
                }
                
                final byte[] printData = escpos.toString().getBytes("UTF-8");

                // Print on background thread
                new Thread(() -> {
                    try {
                        printToPrinter(finalPrinterIP, finalPrinterPort, printData);
                        runOnUiThread(() -> Toast.makeText(MainActivity.this, "Receipt printed", Toast.LENGTH_SHORT).show());
                    } catch (Exception e) {
                        Log.e(TAG, "Print error", e);
                        runOnUiThread(() -> Toast.makeText(MainActivity.this, "Print failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
                    }
                }).start();

                return true;
            } catch (Exception e) {
                Log.e(TAG, "Error processing receipt", e);
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                return false;
            }
        }

        private byte[] hexStringToByteArray(String hex) {
            int len = hex.length();
            byte[] data = new byte[len / 2];
            for (int i = 0; i < len; i += 2) {
                data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                        + Character.digit(hex.charAt(i + 1), 16));
            }
            return data;
        }

        /**
         * Scan the local network for printers (devices with port 9100 open)
         * Returns JSON array of found printer IPs
         */
        @JavascriptInterface
        public String scanForPrinters() {
            Log.d(TAG, "Starting printer scan...");
            
            new Thread(() -> {
                try {
                    java.util.List<String> foundPrinters = new java.util.ArrayList<>();
                    
                    // Get device's local IP address
                    String localIP = getLocalIPAddress();
                    if (localIP == null || localIP.isEmpty()) {
                        Log.e(TAG, "Could not determine local IP address");
                        runOnUiThread(() -> {
                            String js = "if (window.onPrinterScanComplete) { window.onPrinterScanComplete([]); }";
                            webView.evaluateJavascript(js, null);
                        });
                        return;
                    }
                    
                    Log.d(TAG, "Local IP: " + localIP);
                    
                    // Extract subnet (e.g., 192.168.1.x)
                    String[] parts = localIP.split("\\.");
                    if (parts.length != 4) {
                        Log.e(TAG, "Invalid IP format: " + localIP);
                        runOnUiThread(() -> {
                            String js = "if (window.onPrinterScanComplete) { window.onPrinterScanComplete([]); }";
                            webView.evaluateJavascript(js, null);
                        });
                        return;
                    }
                    
                    String subnet = parts[0] + "." + parts[1] + "." + parts[2] + ".";
                    Log.d(TAG, "Scanning subnet: " + subnet + "1-254");
                    
                    // Scan IPs 1-254 on the subnet
                    final java.util.concurrent.atomic.AtomicInteger threadsCompleted = new java.util.concurrent.atomic.AtomicInteger(0);
                    final int totalIPs = 254;
                    final Object lock = new Object();
                    
                    for (int i = 1; i <= 254; i++) {
                        final int finalI = i;
                        new Thread(() -> {
                            String testIP = subnet + finalI;
                            try {
                                // Try to connect to port 9100 with short timeout
                                Socket testSocket = new Socket();
                                testSocket.connect(new InetSocketAddress(testIP, 9100), 300); // 300ms timeout
                                testSocket.close();
                                
                                // If connection succeeded, it's likely a printer
                                synchronized (lock) {
                                    foundPrinters.add(testIP);
                                    Log.d(TAG, "Found printer at: " + testIP);
                                }
                            } catch (Exception e) {
                                // Not a printer or not reachable, ignore
                            } finally {
                                synchronized (lock) {
                                    int completed = threadsCompleted.incrementAndGet();
                                    if (completed == totalIPs) {
                                        // All scans complete, return results
                                        final java.util.List<String> finalResults = new java.util.ArrayList<>(foundPrinters);
                                        runOnUiThread(() -> {
                                            // Convert to JSON array
                                            StringBuilder json = new StringBuilder("[");
                                            for (int j = 0; j < finalResults.size(); j++) {
                                                if (j > 0) json.append(",");
                                                json.append("\"").append(finalResults.get(j)).append("\"");
                                            }
                                            json.append("]");
                                            
                                            String js = "if (window.onPrinterScanComplete) { window.onPrinterScanComplete(" + json.toString() + "); }";
                                            webView.evaluateJavascript(js, null);
                                            Log.d(TAG, "Scan complete. Found " + finalResults.size() + " printer(s)");
                                        });
                                    }
                                }
                            }
                        }).start();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error scanning for printers", e);
                    runOnUiThread(() -> {
                        String js = "if (window.onPrinterScanComplete) { window.onPrinterScanComplete([]); }";
                        webView.evaluateJavascript(js, null);
                    });
                }
            }).start();
            
            return "scanning";
        }
        
        /**
         * Get the device's local IP address
         */
        private String getLocalIPAddress() {
            try {
                java.util.Enumeration<java.net.NetworkInterface> interfaces = java.net.NetworkInterface.getNetworkInterfaces();
                while (interfaces.hasMoreElements()) {
                    java.net.NetworkInterface networkInterface = interfaces.nextElement();
                    java.util.Enumeration<java.net.InetAddress> addresses = networkInterface.getInetAddresses();
                    
                    while (addresses.hasMoreElements()) {
                        java.net.InetAddress address = addresses.nextElement();
                        // Check if it's not loopback and is IPv4
                        if (!address.isLoopbackAddress() && address instanceof java.net.Inet4Address) {
                            String ip = address.getHostAddress();
                            // Skip link-local addresses
                            if (!ip.startsWith("169.254.")) {
                                return ip;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Error getting local IP", e);
            }
            return null;
        }
    }
}
