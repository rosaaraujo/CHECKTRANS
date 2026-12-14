(function () {
    var form = document.querySelector('form.builder-canvas');
    if (!form) {
        return;
    }
    var message = document.querySelector('[data-palette-message]');
    var containers = { item: 'phase', element: 'phase', characteristic: 'element' };
    var missing = { item: 'Añada antes una fase.', element: 'Añada antes una fase.',
        characteristic: 'Añada antes un elemento.' };
    var typeFields = { header: 'headerType', item: 'itemType', characteristic: 'type' };
    var active = {};
    var dragged = null;
    var moving = null;

    var texts = {
        header: { main: 'label', placeholders: { label: 'Etiqueta', code: 'Código', options: 'Opciones (una por línea)' } },
        item: { main: 'description',
            placeholders: { description: 'Descripción', code: 'Código', options: 'Opciones (a-b-c)' } },
        characteristic: { main: 'name', placeholders: { name: 'Característica', options: 'Opciones (a-b-c)' } },
        phase: { icon: 'fas fa-layer-group', named: 'name',
            placeholders: { code: 'Código de fase', name: 'Nombre de la fase', description: 'Descripción de la fase' } },
        element: { icon: 'fas fa-cube', named: 'name', placeholders: { name: 'Nombre del elemento' } }
    };

    function own(row, selector) {
        return Array.from(row.querySelectorAll(selector)).filter(function (element) {
            return element.closest('[data-row]') === row;
        });
    }

    function withIcon(control, icon) {
        var group = document.createElement('div');
        group.className = 'input-group';
        group.innerHTML = '<span class="input-group-text"><i data-type-icon></i></span>';
        control.parentNode.insertBefore(group, control);
        group.appendChild(control);
        group.querySelector('i').className = icon;
        var feedback = group.nextElementSibling;
        if (control.classList.contains('is-invalid') && feedback && feedback.classList.contains('invalid-feedback')) {
            feedback.classList.add('d-block');
        }
        return group;
    }

    function typeIcon(select) {
        var row = select.closest('[data-row]');
        var piece = document.querySelector('[data-piece="' + row.dataset.row + '"][data-type="' + select.value + '"] i');
        return piece ? piece.className : 'fas fa-question';
    }

    function addCaption(row, list, text) {
        var block = own(row, '[data-list="' + list + '"]')[0].parentNode;
        var caption = block.querySelector(':scope > h6');
        if (!caption) {
            caption = document.createElement('h6');
            block.insertBefore(caption, block.firstChild);
        }
        caption.className = 'builder-caption';
        caption.textContent = text;
        block.classList.add('builder-group');
    }

    function addHandle(row) {
        var line = row.classList.contains('row') ? row : row.querySelector('.row');
        var handle = document.createElement('span');
        handle.className = 'builder-handle';
        handle.draggable = true;
        handle.title = 'Arrastrar para mover';
        handle.setAttribute('aria-hidden', 'true');
        handle.innerHTML = '<i class="fas fa-grip-vertical"></i>';
        line.insertBefore(handle, line.firstElementChild);
        handle.addEventListener('dragstart', function (event) {
            moving = row;
            event.dataTransfer.effectAllowed = 'move';
            event.dataTransfer.setData('text/plain', row.dataset.row);
            event.dataTransfer.setDragImage(row, 10, 10);
        });
        handle.addEventListener('dragend', function () {
            moving = null;
            clearTargets();
        });
    }

    function destination(node, y) {
        if (!form.contains(node)) {
            return null;
        }
        var type = moving.dataset.row;
        var row = node.closest('[data-row="' + type + '"]');
        if (row) {
            if (row === moving) {
                return null;
            }
            var box = row.getBoundingClientRect();
            var after = y > box.top + box.height / 2;
            return { list: row.parentNode, before: after ? row.nextElementSibling : row,
                mark: row, style: after ? 'drop-after' : 'drop-before' };
        }
        var holder = containers[type] ? node.closest('[data-row="' + containers[type] + '"]')
            : node.closest('.card');
        var list = holder ? holder.querySelector('[data-list="' + type + 's"]') : null;
        return list ? { list: list, before: null, mark: holder, style: 'drop-target' } : null;
    }

    function addPicker(holder, color, icon) {
        var picker = document.getElementById('appearance-template').content.firstElementChild.cloneNode(true);
        var badge = picker.querySelector('.appearance-badge');

        function show() {
            badge.className = 'appearance-badge appearance-' + (color.value || 'none');
            badge.firstElementChild.className = 'fas fa-' + (icon.value || (color.value ? 'circle' : 'palette'));
            picker.querySelectorAll('[data-color]').forEach(function (option) {
                option.setAttribute('aria-pressed', String(option.dataset.color === color.value));
            });
            picker.querySelectorAll('[data-icon]').forEach(function (option) {
                option.setAttribute('aria-pressed', String(option.dataset.icon === icon.value));
            });
        }

        picker.addEventListener('click', function (event) {
            var option = event.target.closest('[data-color], [data-icon]');
            if (!option) {
                return;
            }
            if (option.hasAttribute('data-color')) {
                color.value = option.dataset.color;
            } else {
                icon.value = option.dataset.icon;
            }
            show();
            form.dispatchEvent(new Event('input'));
        });
        holder.appendChild(picker);
        show();
    }

    function decorate(row) {
        addHandle(row);
        var config = texts[row.dataset.row];
        if (!config) {
            return;
        }
        function field(name) {
            return own(row, '[data-field="' + name + '"]')[0];
        }
        function column(element) {
            return element.closest('[data-row] > div');
        }
        Object.keys(config.placeholders).forEach(function (name) {
            var input = field(name);
            input.placeholder = config.placeholders[name];
            input.setAttribute('aria-label', config.placeholders[name]);
            if (input.tagName === 'TEXTAREA') {
                input.rows = 1;
            }
        });
        own(row, '.form-label').forEach(function (label) {
            label.classList.add('d-none');
        });

        if (config.named) {
            withIcon(field(config.named), config.icon);
        }
        if (row.dataset.row === 'phase') {
            var line = row.querySelector('.row');
            var holder = document.createElement('div');
            holder.className = 'col-auto align-self-end';
            line.insertBefore(holder, line.lastElementChild);
            addPicker(holder, field('color'), field('icon'));
            addCaption(row, 'items', 'Items');
            addCaption(row, 'elements', 'Elementos');
            return;
        }
        column(own(row, '[data-action="remove"]')[0]).classList.add('builder-buttons');
        if (!config.main) {
            column(field(config.named)).classList.add('builder-main');
            return;
        }

        var select = field(typeFields[row.dataset.row]);
        var type = column(select);
        var main = column(field(config.main));
        var required = column(field('required'));
        select.setAttribute('aria-label', 'Tipo');
        var icon = withIcon(select, typeIcon(select)).querySelector('i');
        select.addEventListener('change', function () {
            icon.className = typeIcon(select);
        });

        var text = required.querySelector('.form-label');
        text.className = 'form-check-label ms-1';
        required.appendChild(text);

        type.classList.add('builder-type');
        main.classList.add('builder-main');
        column(field('options')).classList.add('builder-options');
        required.classList.add('builder-required');
        row.insertBefore(type, row.firstElementChild.nextElementSibling);
        row.insertBefore(main, type.nextElementSibling);
        if (field('code')) {
            var code = column(field('code'));
            code.classList.add('builder-code');
            row.insertBefore(code, main.nextElementSibling);
        }
    }

    function lastRow(type) {
        var found = form.querySelectorAll('[data-row="' + type + '"]');
        return found.length ? found[found.length - 1] : null;
    }

    function current(type) {
        return active[type] && form.contains(active[type]) ? active[type] : lastRow(type);
    }

    function remember(target) {
        ['phase', 'element'].forEach(function (type) {
            var row = target.closest('[data-row="' + type + '"]');
            if (row) {
                active[type] = row;
            }
        });
    }

    function reveal(row) {
        var section = row.closest('.collapse');
        if (section && !section.classList.contains('show')) {
            window.bootstrap.Collapse.getOrCreateInstance(section, { toggle: false }).show();
        }
        var phase = row.closest('[data-row="phase"]');
        if (phase && phase.querySelector('[data-phase-body]').classList.contains('d-none')) {
            phase.querySelector('[data-action="toggle"]').click();
        }
    }

    function add(piece, type, container) {
        var button;
        if (containers[piece]) {
            if (!container) {
                message.textContent = missing[piece];
                return;
            }
            reveal(container);
            button = container.querySelector('[data-action="add-' + piece + '"]');
        } else {
            button = form.querySelector('[data-action="add-' + piece + '"]');
            reveal(button);
        }
        message.textContent = '';
        button.click();
        var list = button.parentNode.querySelector('[data-list="' + piece + 's"]');
        var row = list.lastElementChild;
        decorate(row);
        if (type) {
            var select = row.querySelector('[data-field="' + typeFields[piece] + '"]');
            select.value = type;
            select.dispatchEvent(new Event('change', { bubbles: true }));
        }
        remember(row);
        row.querySelector('input').focus();
        row.scrollIntoView({ block: 'nearest' });
    }

    function targetFor(piece, node) {
        if (!form.contains(node)) {
            return null;
        }
        return containers[piece] ? node.closest('[data-row="' + containers[piece] + '"]') : form;
    }

    function clearTargets() {
        document.querySelectorAll('.drop-target, .drop-before, .drop-after').forEach(function (element) {
            element.classList.remove('drop-target', 'drop-before', 'drop-after');
        });
    }

    var picker = document.querySelector('[data-template-picker]');
    if (picker) {
        picker.querySelector('select').addEventListener('change', function () {
            picker.requestSubmit();
        });
    }

    var general = form.querySelector('[data-appearance]');
    addPicker(general, general.querySelector('[name="color"]'), general.querySelector('[name="icon"]'));
    form.querySelectorAll('[data-row]').forEach(decorate);

    document.querySelectorAll('[data-piece]').forEach(function (button) {
        button.addEventListener('click', function () {
            var piece = button.dataset.piece;
            add(piece, button.dataset.type, containers[piece] ? current(containers[piece]) : null);
        });
        button.addEventListener('dragstart', function (event) {
            dragged = button;
            event.dataTransfer.effectAllowed = 'copy';
            event.dataTransfer.setData('text/plain', button.dataset.piece);
        });
        button.addEventListener('dragend', function () {
            dragged = null;
            clearTargets();
        });
    });

    form.addEventListener('focusin', function (event) {
        remember(event.target);
    });

    form.addEventListener('dragover', function (event) {
        if (moving) {
            clearTargets();
            var place = destination(event.target, event.clientY);
            if (place) {
                event.preventDefault();
                place.mark.classList.add(place.style);
            }
            return;
        }
        if (!dragged) {
            return;
        }
        clearTargets();
        var target = targetFor(dragged.dataset.piece, event.target);
        if (target) {
            event.preventDefault();
            target.classList.add('drop-target');
        }
    });

    form.addEventListener('drop', function (event) {
        if (moving) {
            event.preventDefault();
            var place = destination(event.target, event.clientY);
            clearTargets();
            if (place) {
                place.list.insertBefore(moving, place.before);
                reveal(moving);
                remember(moving);
                form.dispatchEvent(new Event('input'));
            }
            return;
        }
        if (!dragged) {
            return;
        }
        event.preventDefault();
        var piece = dragged.dataset.piece;
        var target = targetFor(piece, event.target);
        clearTargets();
        if (target) {
            add(piece, dragged.dataset.type, target);
        }
    });
}());
