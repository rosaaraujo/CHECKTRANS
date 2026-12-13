(function () {
    var form = document.querySelector('form[data-editor]');
    if (!form) {
        return;
    }
    var dirty = form.dataset.unsaved === 'true';

    function rows(container, type) {
        return Array.from(container.querySelectorAll(':scope > [data-row="' + type + '"]'));
    }

    function nameFields(row, prefix) {
        row.querySelectorAll('[data-field]').forEach(function (field) {
            if (field.closest('[data-row]') === row) {
                field.name = prefix + field.dataset.field;
            }
        });
    }

    function renumber() {
        rows(form.querySelector('[data-list="headers"]'), 'header').forEach(function (row, h) {
            nameFields(row, 'headers[' + h + '].');
        });
        rows(form.querySelector('[data-list="phases"]'), 'phase').forEach(function (phase, p) {
            nameFields(phase, 'phases[' + p + '].');
            rows(phase.querySelector('[data-list="items"]'), 'item').forEach(function (item, i) {
                nameFields(item, 'phases[' + p + '].items[' + i + '].');
            });
            rows(phase.querySelector('[data-list="elements"]'), 'element').forEach(function (element, e) {
                var prefix = 'phases[' + p + '].elements[' + e + '].';
                nameFields(element, prefix);
                rows(element.querySelector('[data-list="characteristics"]'), 'characteristic')
                    .forEach(function (characteristic, c) {
                        nameFields(characteristic, prefix + 'characteristics[' + c + '].');
                    });
            });
        });
    }

    function showOptions(select) {
        var options = select.closest('[data-row]').querySelector('[data-options]');
        options.classList.toggle('d-none', select.value !== select.dataset.optionsWhen);
    }

    function addRow(templateId, container) {
        var row = document.getElementById(templateId).content.firstElementChild.cloneNode(true);
        container.appendChild(row);
        row.querySelectorAll('[data-options-when]').forEach(showOptions);
        renumber();
        row.querySelector('input').focus();
        dirty = true;
    }

    function move(row, step) {
        var sibling = step < 0 ? row.previousElementSibling : row.nextElementSibling;
        if (!sibling) {
            return;
        }
        row.parentNode.insertBefore(row, step < 0 ? sibling : sibling.nextElementSibling);
        renumber();
        dirty = true;
    }

    function isFilledRequired(row) {
        if (row.dataset.row === 'phase' || row.dataset.row === 'element') {
            return false;
        }
        var required = row.querySelector('[data-field="required"]');
        var key = row.querySelector('[data-field="code"]') || row.querySelector('[data-field="name"]');
        return required.checked && key.value.trim() !== '';
    }

    function remove(row) {
        if (row.dataset.row === 'phase' && row.querySelector('[data-row="item"], [data-row="element"]')
                && !window.confirm('¿Eliminar la fase con todos sus items y elementos?')) {
            return;
        }
        if (row.dataset.row === 'element' && row.querySelector('[data-row="characteristic"]')
                && !window.confirm('¿Eliminar el elemento con todas sus características?')) {
            return;
        }
        if (form.dataset.confirmRequired && isFilledRequired(row)
                && !window.confirm('Es un elemento obligatorio. \u00bfQuitarlo de la lista?')) {
            return;
        }
        row.remove();
        renumber();
        dirty = true;
    }

    function toggle(button) {
        var body = button.closest('[data-row="phase"]').querySelector('[data-phase-body]');
        var hidden = body.classList.toggle('d-none');
        button.setAttribute('aria-expanded', String(!hidden));
        button.querySelector('i').className = hidden ? 'fas fa-chevron-right' : 'fas fa-chevron-down';
    }

    form.addEventListener('click', function (event) {
        var button = event.target.closest('button[data-action]');
        if (!button) {
            return;
        }
        var action = button.dataset.action;
        if (action === 'add-header') {
            addRow('header-template', form.querySelector('[data-list="headers"]'));
        } else if (action === 'add-phase') {
            addRow('phase-template', form.querySelector('[data-list="phases"]'));
        } else if (action === 'add-item') {
            addRow('item-template', button.parentNode.querySelector('[data-list="items"]'));
        } else if (action === 'add-element') {
            addRow('element-template', button.parentNode.querySelector('[data-list="elements"]'));
        } else if (action === 'add-characteristic') {
            addRow('characteristic-template', button.parentNode.querySelector('[data-list="characteristics"]'));
        } else if (action === 'toggle') {
            toggle(button);
        } else if (action === 'remove') {
            remove(button.closest('[data-row]'));
        } else {
            move(button.closest('[data-row]'), action === 'up' ? -1 : 1);
        }
    });

    form.addEventListener('input', function () {
        dirty = true;
    });

    form.addEventListener('change', function (event) {
        dirty = true;
        if (event.target.dataset.optionsWhen) {
            showOptions(event.target);
        }
    });

    form.addEventListener('submit', function () {
        renumber();
        dirty = false;
    });

    window.addEventListener('beforeunload', function (event) {
        if (dirty) {
            event.preventDefault();
            event.returnValue = '';
        }
    });

    form.querySelectorAll('[data-options-when]').forEach(showOptions);
    renumber();
}());
