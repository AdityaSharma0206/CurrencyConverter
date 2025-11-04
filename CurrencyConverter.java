import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CurrencyConverter extends JFrame {
    private JComboBox<String> sourceCurrencyComboBox;
    private JComboBox<String> targetCurrencyComboBox;
    private JTextField amountField;
    private JTextArea resultArea;
    private JButton convertButton;
    private final HashMap<String, String> currencySymbols;

    public CurrencyConverter() {
        setTitle("💱 Currency Converter");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new GridBagLayout());
        getContentPane().setBackground(new Color(240, 248, 255));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 8, 8, 8);

        // Currency list
        String[] currencies = {"USD", "INR", "EUR", "GBP", "JPY", "AUD", "CAD", "CNY", "SAR", "NZD"};
        sourceCurrencyComboBox = new JComboBox<>(currencies);
        targetCurrencyComboBox = new JComboBox<>(currencies);

        // Currency symbols
        currencySymbols = new HashMap<>();
        currencySymbols.put("USD", "$");
        currencySymbols.put("INR", "₹");
        currencySymbols.put("EUR", "€");
        currencySymbols.put("GBP", "£");
        currencySymbols.put("JPY", "¥");
        currencySymbols.put("AUD", "A$");
        currencySymbols.put("CAD", "C$");
        currencySymbols.put("CNY", "¥");
        currencySymbols.put("SAR", "﷼");
        currencySymbols.put("NZD", "NZ$");

        gbc.gridx = 0; gbc.gridy = 0;
        add(new JLabel("From:"), gbc);
        gbc.gridx = 1;
        add(sourceCurrencyComboBox, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        add(new JLabel("To:"), gbc);
        gbc.gridx = 1;
        add(targetCurrencyComboBox, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        add(new JLabel("Amount:"), gbc);
        gbc.gridx = 1;
        amountField = new JTextField();
        add(amountField, gbc);

        convertButton = new JButton("Convert 💰");
        convertButton.setBackground(new Color(70, 130, 180));
        convertButton.setForeground(Color.WHITE);
        convertButton.setFont(new Font("Arial", Font.BOLD, 14));
        convertButton.addActionListener(e -> startConversion());
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2;
        add(convertButton, gbc);

        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2;
        resultArea = new JTextArea(4, 30);
        resultArea.setEditable(false);
        resultArea.setFont(new Font("Arial", Font.BOLD, 14));
        resultArea.setBackground(new Color(255, 255, 240));
        resultArea.setLineWrap(true);
        resultArea.setWrapStyleWord(true);
        add(new JScrollPane(resultArea), gbc);

        setSize(460, 320);
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void startConversion() {
        String amountText = amountField.getText().trim();
        if (amountText.isEmpty()) {
            resultArea.setText("Please enter an amount.");
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException ex) {
            resultArea.setText("Invalid amount. Enter a numeric value.");
            return;
        }

        String from = (String) sourceCurrencyComboBox.getSelectedItem();
        String to = (String) targetCurrencyComboBox.getSelectedItem();
        if (from.equals(to)) {
            resultArea.setText(String.format("%.2f %s%s = %.2f %s%s (same currency)",
                    amount, currencySymbols.get(from), from, amount, currencySymbols.get(to), to));
            return;
        }

        resultArea.setText("Fetching latest rates for " + from + " → " + to + " ...");
        convertButton.setEnabled(false);

        new Thread(() -> {
            try {
                double rate = fetchRate(from, to);
                if (rate <= 0) {
                    SwingUtilities.invokeLater(() -> {
                        resultArea.setText("Could not retrieve valid rate.");
                        convertButton.setEnabled(true);
                    });
                    return;
                }

                double converted = amount * rate;
                SwingUtilities.invokeLater(() -> {
                    resultArea.setText(String.format(
                            "%.2f %s%s = %.2f %s%s\n(Exchange Rate: %.4f)",
                            amount, currencySymbols.get(from), from,
                            converted, currencySymbols.get(to), to, rate));
                    convertButton.setEnabled(true);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    resultArea.setText("Error: " + ex.getMessage() +
                            "\nPlease check your internet connection or try again later.");
                    convertButton.setEnabled(true);
                });
            }
        }).start();
    }

    // ✅ Fetches the exchange rate using Frankfurter API (no key required)
    private double fetchRate(String base, String target) throws Exception {
        String api = "https://api.frankfurter.app/latest?from=" + base + "&to=" + target;
        URL url = new URL(api);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(10000);

        int code = conn.getResponseCode();
        if (code != 200) throw new Exception("HTTP error " + code);

        BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = in.readLine()) != null) sb.append(line);
        in.close();

        String json = sb.toString();
        Pattern p = Pattern.compile("\"" + target + "\"\\s*:\\s*([0-9]+\\.?[0-9]*)");
        Matcher m = p.matcher(json);
        if (m.find()) {
            return Double.parseDouble(m.group(1));
        } else {
            throw new Exception("Rate not found in response: " + json);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(CurrencyConverter::new);
    }
}
