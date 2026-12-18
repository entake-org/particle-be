package io.entake.particle.aws.database;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class DynamoFilterExpressionBuilder {

    private final List<String> expressionList = new ArrayList<>();
    private final List<DynamoExpressionAttribute> attributes = new ArrayList<>();
    private boolean expectingExpression = true;

    public DynamoFilterExpressionBuilder expression(DynamoExpressionAttribute attribute) {
        if (!expectingExpression) {
            throw new IllegalStateException("A logical operator is required before the next expression");
        }
        DynamoExpressionAttribute expressionAttribute = Objects.requireNonNull(attribute, "attribute");
        expressionList.add(expressionAttribute.getFilterExpression());
        attributes.add(expressionAttribute);
        expectingExpression = false;
        return this;
    }

    public DynamoFilterExpressionBuilder and() {
        return logicalOperator(" AND ");
    }

    public DynamoFilterExpressionBuilder or() {
        return logicalOperator(" OR ");
    }

    public String build() {
        if (expectingExpression && !expressionList.isEmpty()) {
            throw new IllegalStateException("A filter expression cannot end with a logical operator");
        }

        return String.join("", expressionList);
    }

    public List<DynamoExpressionAttribute> attributes() {
        return List.copyOf(attributes);
    }

    private DynamoFilterExpressionBuilder logicalOperator(String operator) {
        if (expectingExpression) {
            throw new IllegalStateException("A filter expression must precede a logical operator");
        }
        expressionList.add(operator);
        expectingExpression = true;
        return this;
    }

}
