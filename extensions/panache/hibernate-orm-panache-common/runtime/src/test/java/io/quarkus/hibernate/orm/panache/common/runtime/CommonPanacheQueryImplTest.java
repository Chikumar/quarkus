package io.quarkus.hibernate.orm.panache.common.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;

import org.hibernate.SharedSessionContract;
import org.hibernate.query.restriction.Restriction;
import org.junit.jupiter.api.Test;

/**
 * Tests for CommonPanacheQueryImpl to verify restriction field handling.
 * These tests verify the bug fixes related to restriction field preservation
 * in copy constructors (used by project() and other methods).
 */
public class CommonPanacheQueryImplTest {

    @Test
    public void testCopyConstructorPreservesRestriction() throws Exception {
        // Given: a mock session and restriction
        SharedSessionContract mockSession = mock(SharedSessionContract.class);
        @SuppressWarnings("unchecked")
        Restriction<Object> mockRestriction = (Restriction<Object>) mock(Restriction.class);

        // Create a query with a restriction using the restriction constructor
        CommonPanacheQueryImpl<Object> originalQuery = new CommonPanacheQueryImpl<>(
                mockSession, Object.class, "FROM Object", mockRestriction);

        // Use reflection to access the restriction field
        java.lang.reflect.Field restrictionField = CommonPanacheQueryImpl.class.getDeclaredField("restriction");
        restrictionField.setAccessible(true);
        Object originalRestrictionValue = restrictionField.get(originalQuery);
        assertNotNull(originalRestrictionValue, "Original query should have restriction set");

        // When: creating a new query via the private copy constructor (simulating project())
        // We use reflection to call the private copy constructor
        java.lang.reflect.Constructor<?> copyConstructor = CommonPanacheQueryImpl.class.getDeclaredConstructor(
                CommonPanacheQueryImpl.class, String.class, String.class, Class.class);
        copyConstructor.setAccessible(true);

        @SuppressWarnings("unchecked")
        CommonPanacheQueryImpl<String> copiedQuery = (CommonPanacheQueryImpl<String>) copyConstructor.newInstance(
                originalQuery, "SELECT ...", null, String.class);

        // Then: the restriction should be preserved in the copied query
        Object copiedRestrictionValue = restrictionField.get(copiedQuery);
        assertNotNull(copiedRestrictionValue, "Copied query should preserve restriction");
        assertEquals(originalRestrictionValue, copiedRestrictionValue,
                "Restriction should be the same object in both queries");
    }

    @Test
    public void testCopyConstructorWithoutRestriction() throws Exception {
        // Given: a query without restriction
        SharedSessionContract mockSession = mock(SharedSessionContract.class);
        CommonPanacheQueryImpl<Object> originalQuery = new CommonPanacheQueryImpl<>(
                mockSession, Object.class, "FROM Object", null, null, null);

        // Use reflection to access the restriction field
        java.lang.reflect.Field restrictionField = CommonPanacheQueryImpl.class.getDeclaredField("restriction");
        restrictionField.setAccessible(true);
        Object originalRestrictionValue = restrictionField.get(originalQuery);
        assertNull(originalRestrictionValue, "Original query should not have restriction set");

        // When: creating a new query via the private copy constructor
        java.lang.reflect.Constructor<?> copyConstructor = CommonPanacheQueryImpl.class.getDeclaredConstructor(
                CommonPanacheQueryImpl.class, String.class, String.class, Class.class);
        copyConstructor.setAccessible(true);

        @SuppressWarnings("unchecked")
        CommonPanacheQueryImpl<String> copiedQuery = (CommonPanacheQueryImpl<String>) copyConstructor.newInstance(
                originalQuery, "SELECT ...", null, String.class);

        // Then: the restriction should still be null
        Object copiedRestrictionValue = restrictionField.get(copiedQuery);
        assertNull(copiedRestrictionValue, "Copied query should not have restriction");
    }

    @Test
    public void testRestrictionFieldPreservedInCopyWithProjectionType() throws Exception {
        // Given: a query with restriction
        SharedSessionContract mockSession = mock(SharedSessionContract.class);
        @SuppressWarnings("unchecked")
        Restriction<Object> mockRestriction = (Restriction<Object>) mock(Restriction.class);

        CommonPanacheQueryImpl<Object> originalQuery = new CommonPanacheQueryImpl<>(
                mockSession, Object.class, "FROM Object", mockRestriction);

        // When: creating a projection query via private copy constructor (which sets projectionType)
        java.lang.reflect.Constructor<?> copyConstructor = CommonPanacheQueryImpl.class.getDeclaredConstructor(
                CommonPanacheQueryImpl.class, String.class, String.class, Class.class);
        copyConstructor.setAccessible(true);

        @SuppressWarnings("unchecked")
        CommonPanacheQueryImpl<String> projectionQuery = (CommonPanacheQueryImpl<String>) copyConstructor.newInstance(
                originalQuery, "SELECT ...", null, String.class);

        // Then: verify both fields are set
        java.lang.reflect.Field restrictionField = CommonPanacheQueryImpl.class.getDeclaredField("restriction");
        restrictionField.setAccessible(true);
        Object restrictionValue = restrictionField.get(projectionQuery);
        assertNotNull(restrictionValue, "Restriction should be preserved");

        java.lang.reflect.Field projectionTypeField = CommonPanacheQueryImpl.class.getDeclaredField("projectionType");
        projectionTypeField.setAccessible(true);
        Object projectionTypeValue = projectionTypeField.get(projectionQuery);
        assertNotNull(projectionTypeValue, "ProjectionType should be set");
        assertEquals(String.class, projectionTypeValue, "ProjectionType should be String.class");
    }
}
