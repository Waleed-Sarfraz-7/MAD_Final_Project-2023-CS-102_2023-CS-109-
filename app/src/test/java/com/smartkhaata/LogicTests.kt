package com.smartkhaata

import com.smartkhaata.utils.JsonHelper
import com.smartkhaata.utils.ValidationHelper
import com.smartkhaata.viewmodels.ProductViewModel
import com.smartkhaata.room.entities.ProductEntity
import com.smartkhaata.room.entities.PendingApprovalEntity
import com.smartkhaata.room.entities.CustomerEntity
import com.smartkhaata.room.entities.SupplierEntity
import com.smartkhaata.room.relations.CustomerWithBalance
import com.smartkhaata.room.relations.SupplierWithBalance
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for core business logic and utility functions.
 * Run these using: ./gradlew test
 */
class LogicTests {

    // ── ValidationHelper Name Tests ───────────────────────────────────────────

    @Test
    fun `test valid name`() {
        assertTrue(ValidationHelper.isValidName("John Doe"))
        assertTrue(ValidationHelper.isValidName("ABC"))
    }

    @Test
    fun `test invalid short name`() {
        assertFalse(ValidationHelper.isValidName("Jo"))
        assertFalse(ValidationHelper.isValidName("  "))
        assertFalse(ValidationHelper.isValidName(""))
    }

    // ── ValidationHelper Address Tests ────────────────────────────────────────

    @Test
    fun `test valid address`() {
        assertTrue(ValidationHelper.isValidAddress("123 Street"))
        assertTrue(ValidationHelper.isValidAddress("Avenue 5"))
    }

    @Test
    fun `test invalid short address`() {
        assertFalse(ValidationHelper.isValidAddress("Road"))
        assertFalse(ValidationHelper.isValidAddress("  "))
        assertFalse(ValidationHelper.isValidAddress(""))
    }

    // ── ValidationHelper Phone Tests ─────────────────────────────────────────

    @Test
    fun `test valid PK phone number`() {
        assertTrue(ValidationHelper.isValidPhone("03250340295"))
        assertTrue(ValidationHelper.isValidPhone("+923250340295"))
    }

    @Test
    fun `test invalid short phone number`() {
        assertFalse(ValidationHelper.isValidPhone("12345"))
        assertFalse(ValidationHelper.isValidPhone(""))
    }

    @Test
    fun `test phone validation with invalid characters`() {
        assertFalse(ValidationHelper.isValidPhone("0300-1234567")) // Hyphens are not allowed before replacement
        assertFalse(ValidationHelper.isValidPhone("0300abc4567"))
    }

    @Test
    fun `test phone validation with length boundaries`() {
        assertFalse(ValidationHelper.isValidPhone("03001234567890123")) // Too long (> 13 digits)
        assertFalse(ValidationHelper.isValidPhone("123456789")) // Too short (< 10 digits)
    }

    // ── ValidationHelper Phone Normalization Tests ───────────────────────────

    @Test
    fun `test phone normalization - leading zero vs +92`() {
        val norm1 = ValidationHelper.normalizePhone("03250340295")
        val norm2 = ValidationHelper.normalizePhone("+923250340295")
        assertEquals("3250340295", norm1)
        assertEquals("3250340295", norm2)
        assertEquals(norm1, norm2)
    }

    @Test
    fun `test phone normalization - with spaces`() {
        val norm = ValidationHelper.normalizePhone("0325 0340 295")
        assertEquals("3250340295", norm)
    }

    @Test
    fun `test phone normalization - short number`() {
        // Fallback checks when digits count is less than 10
        assertEquals("12345", ValidationHelper.normalizePhone("12345"))
    }

    @Test
    fun `test phone normalization - empty phone`() {
        assertEquals("", ValidationHelper.normalizePhone(""))
    }

    // ── ValidationHelper Duplicate Checking Tests ─────────────────────────────

    @Test
    fun `test duplicate phone in customer list`() {
        val list = listOf(
            CustomerEntity("c1", "Alice", "03001234567", "Address A"),
            CustomerEntity("c2", "Bob", "03117654321", "Address B")
        )
        assertTrue(ValidationHelper.isPhoneDuplicate("03001234567", list))
        assertTrue(ValidationHelper.isPhoneDuplicate("+923117654321", list))
        assertFalse(ValidationHelper.isPhoneDuplicate("03229998877", list))
    }

    @Test
    fun `test duplicate phone in supplier list`() {
        val list = listOf(
            SupplierEntity("s1", "Supplier One", "03335554433"),
            SupplierEntity("s2", "Supplier Two", "03446667788")
        )
        assertTrue(ValidationHelper.isPhoneDuplicate("03335554433", list))
        assertFalse(ValidationHelper.isPhoneDuplicate("03001234567", list))
    }

    @Test
    fun `test duplicate phone but excluded by ID`() {
        // Useful when updating an existing customer/supplier and checking if phone is duplicate, but ignoring itself
        val list = listOf(
            CustomerEntity("c1", "Alice", "03001234567", "Address A")
        )
        assertFalse(ValidationHelper.isPhoneDuplicate("03001234567", list, excludeId = "c1"))
    }

    @Test
    fun `test duplicate product name check`() {
        val list = listOf(
            ProductEntity("1", "Rice", 100.0, 10.0, "kg"),
            ProductEntity("2", "Sugar", 80.0, 5.0, "kg")
        )
        // Case insensitive match
        assertTrue(ValidationHelper.isProductNameDuplicate("rice", list))
        assertTrue(ValidationHelper.isProductNameDuplicate("  SUGAR  ", list))
        assertFalse(ValidationHelper.isProductNameDuplicate("Flour", list))
    }

    @Test
    fun `test product name duplicate but excluded by ID`() {
        val list = listOf(
            ProductEntity("1", "Rice", 100.0, 10.0, "kg")
        )
        assertFalse(ValidationHelper.isProductNameDuplicate("Rice", list, excludeId = "1"))
        assertTrue(ValidationHelper.isProductNameDuplicate("Rice", list, excludeId = "2"))
    }

    // ── ValidationHelper Already Pending Tests ───────────────────────────────

    @Test
    fun `test already pending check - product`() {
        val pending = listOf(
            PendingApprovalEntity("p1", "product", "Milk", "desc", "{}", "w1", "Worker", 0L)
        )
        assertTrue(ValidationHelper.isAlreadyPending("milk", "product", pending))
        assertFalse(ValidationHelper.isAlreadyPending("Bread", "product", pending))
    }

    @Test
    fun `test already pending check - product with casing difference`() {
        val pending = listOf(
            PendingApprovalEntity("p1", "product", "mIlK", "desc", "{}", "w1", "Worker", 0L)
        )
        assertTrue(ValidationHelper.isAlreadyPending("MILK", "product", pending))
    }

    @Test
    fun `test already pending check - customer phone`() {
        val dataJson = "{\"phone\":\"03001234567\"}"
        val pending = listOf(
            PendingApprovalEntity("p2", "customer", "Ali", "desc", dataJson, "w1", "Worker", 0L)
        )
        assertTrue(ValidationHelper.isAlreadyPending("+923001234567", "customer", pending))
        assertFalse(ValidationHelper.isAlreadyPending("03117654321", "customer", pending))
    }

    @Test
    fun `test already pending check - empty pending list`() {
        assertFalse(ValidationHelper.isAlreadyPending("milk", "product", emptyList()))
        assertFalse(ValidationHelper.isAlreadyPending("03001234567", "customer", emptyList()))
    }

    @Test
    fun `test already pending check - type mismatch`() {
        val dataJson = "{\"phone\":\"03001234567\"}"
        val pending = listOf(
            PendingApprovalEntity("p2", "customer", "Ali", "desc", dataJson, "w1", "Worker", 0L)
        )
        // Value is same but type is supplier instead of customer
        assertFalse(ValidationHelper.isAlreadyPending("03001234567", "supplier", pending))
    }

    // ── JsonHelper Tests ─────────────────────────────────────────────────────

    @Test
    fun `test currency formatting`() {
        assertEquals("Rs. 1,250.50", JsonHelper.formatCurrency(1250.5, "Rs."))
        assertEquals("$ 500.00", JsonHelper.formatCurrency(500.0, "$"))
    }

    @Test
    fun `test currency formatting with zero and negative values`() {
        assertEquals("Rs. 0.00", JsonHelper.formatCurrency(0.0, "Rs."))
        assertEquals("$ -100.50", JsonHelper.formatCurrency(-100.5, "$"))
    }

    @Test
    fun `test date formatting long style`() {
        val millis = 1717200000000L // Jun 1 2024 (1717200000000L is GMT, local format depends on JVM timezone, but pattern is dd MMM yyyy)
        val formatted = JsonHelper.formatDate(millis)
        // Ensure formatting has month name e.g. "Jun"
        assertTrue(formatted.contains("Jun") || formatted.contains("June"))
    }

    @Test
    fun `test date formatting`() {
        val millis = 1717200000000L // Jun 1 2024
        val formatted = JsonHelper.formatDateOnly(millis)
        assertEquals("01/06/2024", formatted)
    }

    @Test
    fun `test ID generation uniqueness`() {
        val id1 = JsonHelper.generateId()
        val id2 = JsonHelper.generateId()
        assertNotEquals(id1, id2)
        assertEquals(16, id1.length) // Millis (13 digits) + random (3 digits) = 16 digits
    }

    // ── ProductViewModel Logic Tests ─────────────────────────────────────────

    @Test
    fun `test format quantity - kg decimal`() {
        assertEquals("2.5 kg", ProductViewModel.formatQuantity(2.5, "kg"))
    }

    @Test
    fun `test format quantity - kg whole`() {
        assertEquals("5 kg", ProductViewModel.formatQuantity(5.0, "kg"))
    }

    @Test
    fun `test format quantity - pcs`() {
        assertEquals("10 pcs", ProductViewModel.formatQuantity(10.7, "pcs")) // pieces should be whole
    }

    @Test
    fun `test format quantity - zero values`() {
        assertEquals("0 kg", ProductViewModel.formatQuantity(0.0, "kg"))
        assertEquals("0 pcs", ProductViewModel.formatQuantity(0.0, "pcs"))
    }
}
