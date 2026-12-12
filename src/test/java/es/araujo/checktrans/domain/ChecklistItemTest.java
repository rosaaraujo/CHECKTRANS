package es.araujo.checktrans.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ChecklistItemTest {

    @Test
    void shouldCreateChecklistItem() {
        ChecklistItem item = new ChecklistItem();
        item.setDescription("Frenos en buen estado");
        item.setItemOrder(1);

        assertEquals("Frenos en buen estado", item.getDescription());
        assertEquals(1, item.getItemOrder());
    }
}
