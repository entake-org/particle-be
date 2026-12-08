package io.entake.particle.aws.database;

import junit.framework.TestCase;

public class DynamoExpressionAttributeTest extends TestCase {

    public void testFilterExpressionDoesNotInterpolateAttributeName() {
        String key = "name) OR attribute_exists(secret)";
        DynamoExpressionAttribute attribute = new DynamoExpressionAttribute(key, "value", "equals");

        String expression = attribute.getFilterExpression();
        assertFalse(expression.contains(key));
        assertEquals(key, attribute.getExpressionAttributeName().getValue());
        assertTrue(expression.contains(attribute.getExpressionAttributeName().getKey()));
        assertTrue(expression.contains(attribute.getExpressionAttributeValue().getKey()));
    }

    public void testSameAttributeUsesDistinctValuePlaceholders() {
        DynamoExpressionAttribute first = new DynamoExpressionAttribute("status", "active", "equals");
        DynamoExpressionAttribute second = new DynamoExpressionAttribute("status", "inactive", "notEquals");

        assertFalse(first.getExpressionAttributeValue().getKey()
                .equals(second.getExpressionAttributeValue().getKey()));
    }

    public void testUnsupportedOperatorIsRejected() {
        DynamoExpressionAttribute attribute = new DynamoExpressionAttribute("status", "active", "delete");

        try {
            attribute.getFilterExpression();
            fail("Expected an unsupported operator to be rejected");
        } catch (IllegalArgumentException expected) {
            // Expected.
        }
    }

    public void testBuilderComposesTypedExpressions() {
        DynamoExpressionAttribute first = new DynamoExpressionAttribute("status", "active", "equals");
        DynamoExpressionAttribute second = new DynamoExpressionAttribute("status", "inactive", "notEquals");
        DynamoFilterExpressionBuilder builder = new DynamoFilterExpressionBuilder()
                .expression(first)
                .and()
                .expression(second);

        assertEquals(first.getFilterExpression() + " AND " + second.getFilterExpression(), builder.build());
        assertEquals(2, builder.attributes().size());
    }

    public void testBuilderRejectsLogicalOperatorWithoutExpression() {
        try {
            new DynamoFilterExpressionBuilder().and();
            fail("Expected a logical operator without an expression to be rejected");
        } catch (IllegalStateException expected) {
            // Expected.
        }
    }

    public void testBuilderRejectsTrailingLogicalOperator() {
        try {
            new DynamoFilterExpressionBuilder()
                    .expression(new DynamoExpressionAttribute("status", "active", "equals"))
                    .or()
                    .build();
            fail("Expected a trailing logical operator to be rejected");
        } catch (IllegalStateException expected) {
            // Expected.
        }
    }
}