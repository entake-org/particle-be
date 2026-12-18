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

    public void testContainsOperatorAndMutablePropertyAccessors() {
        DynamoExpressionAttribute attribute = new DynamoExpressionAttribute();
        attribute.setKey("description");
        attribute.setValue("sample");
        attribute.setOperator("contains");

        assertEquals("description", attribute.getKey());
        assertEquals("sample", attribute.getValue());
        assertEquals("contains", attribute.getOperator());
        assertEquals("contains(" + attribute.getExpressionAttributeName().getKey() + ", "
                + attribute.getExpressionAttributeValue().getKey() + ")", attribute.getFilterExpression());
    }

    public void testBlankNameAndNullOperatorAreRejected() {
        assertInvalid(new DynamoExpressionAttribute("  ", "value", "equals"), "Attribute name");
        assertInvalid(new DynamoExpressionAttribute("status", "value", null), "Operator");
    }

    private void assertInvalid(DynamoExpressionAttribute attribute, String messagePart) {
        try {
            attribute.getFilterExpression();
            fail("Expected an invalid expression attribute to be rejected");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains(messagePart));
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

    public void testEmptyBuilderAndOrCompositionAndNullAttribute() {
        assertEquals("", new DynamoFilterExpressionBuilder().build());
        DynamoExpressionAttribute first = new DynamoExpressionAttribute("name", "one", "equals");
        DynamoExpressionAttribute second = new DynamoExpressionAttribute("name", "two", "equals");
        DynamoFilterExpressionBuilder builder = new DynamoFilterExpressionBuilder().expression(first).or().expression(second);

        assertEquals(first.getFilterExpression() + " OR " + second.getFilterExpression(), builder.build());
        try {
            new DynamoFilterExpressionBuilder().expression(null);
            fail("Expected null filter attributes to be rejected");
        } catch (NullPointerException expected) {
            assertEquals("attribute", expected.getMessage());
        }
    }
}