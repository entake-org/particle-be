package io.entake.particle.aws.database;

import java.util.AbstractMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

public class DynamoExpressionAttribute {

    private static final AtomicLong NEXT_EXPRESSION_ID = new AtomicLong();

    private String key;
    private String value;
    private String operator;
    private final long expressionId = NEXT_EXPRESSION_ID.getAndIncrement();

    public DynamoExpressionAttribute() {

    }

    public DynamoExpressionAttribute(String key, String value, String operator) {
        this.key = key;
        this.value = value;
        this.operator = operator;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public Map.Entry<String, Object> getExpressionAttributeValue() {
        return new AbstractMap.SimpleEntry<>(valuePlaceholder(), value);
    }

    public Map.Entry<String, Object> getExpressionAttributeName() {
        return new AbstractMap.SimpleEntry<>(namePlaceholder(), key);
    }

    public String getFilterExpression() {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("Attribute name must not be blank");
        }
        if (operator == null) {
            throw new IllegalArgumentException("Operator must not be null");
        }

        return switch (operator) {
            case "contains" -> "contains(" + namePlaceholder() + ", " + valuePlaceholder() + ")";
            case "equals" -> namePlaceholder() + " = " + valuePlaceholder();
            case "notEquals" -> namePlaceholder() + " != " + valuePlaceholder();
            default -> throw new IllegalArgumentException("Unsupported DynamoDB filter operator: " + operator);
        };
    }

    private String namePlaceholder() {
        return "#attribute" + expressionId;
    }

    private String valuePlaceholder() {
        return ":value" + expressionId;
    }
}
