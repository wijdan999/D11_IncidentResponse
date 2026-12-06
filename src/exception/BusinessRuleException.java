package exception;

public class BusinessRuleException extends Exception {
    private final String ruleCode;
    private final String suggestion;

    public BusinessRuleException(String ruleCode, String message) {
        this(ruleCode, message, null);
    }

    // suggestion dipakai antarmuka untuk menampilkan "Saran: ..." (mis. analis lain yang memenuhi syarat)
    public BusinessRuleException(String ruleCode, String message, String suggestion) {
        super(message);
        this.ruleCode = ruleCode;
        this.suggestion = suggestion;
    }

    public String getRuleCode() { return ruleCode; }
    public String getSuggestion() { return suggestion; }
}