(function () {
    var sheet = document.querySelector('[data-sheet]');
    var form = document.querySelector('[data-layout-form]');
    if (!sheet || !form) {
        return;
    }
    var PAGE = { width: 210, height: 297 };
    var MIN = 5;
    var GRID = 5;
    var MARGIN = 10;
    var MAX_PIECES = 300;
    var LETTER = { normal: 9.5, heading: 14, min: 4, step: 0.5 };
    var CQW_PER_POINT = 25.4 / 72 / PAGE.width * 100;
    var LINE = 4.53;
    var ROW_PADDING = 1.5;
    var IMAGE_ROW = 46;
    var CHARACTER = 1.7;
    var parts = Array.from(document.querySelectorAll('[data-part]'));
    var message = document.querySelector('[data-layout-message]');
    var snap = document.querySelector('[data-snap]');
    var undo = document.querySelector('[data-undo]');
    var properties = document.querySelector('[data-properties]');
    var fields = Array.from(document.querySelectorAll('[data-field]'));
    var pieces = read(form.elements.content.value);
    var saved = JSON.stringify(pieces);
    var restored = document.querySelector('[data-layout-error]') !== null;
    var history = [];
    var selected = -1;
    var sending = false;

    function read(text) {
        try {
            var value = JSON.parse(text);
            return Array.isArray(value) ? value.filter(function (piece) {
                return piece && typeof piece === 'object';
            }) : [];
        } catch (error) {
            return [];
        }
    }

    function clamp(value, min, max) {
        return Math.min(Math.max(value, min), Math.max(min, max));
    }

    function round(value) {
        return Math.round(value * 10) / 10;
    }

    function fit(value) {
        return snap.checked ? Math.round(value / GRID) * GRID : round(value);
    }

    function millimetres() {
        return PAGE.width / sheet.getBoundingClientRect().width;
    }

    function partOf(piece) {
        return parts.find(function (part) {
            return part.dataset.type === piece.type
                && (part.dataset.phase || null) === (piece.phase || null)
                && (part.dataset.code || null) === (piece.code || null);
        });
    }

    function nameOf(piece) {
        var part = partOf(piece);
        if (!part) {
            return 'Ya no existe: ' + (piece.code || piece.phase || piece.type);
        }
        var label = part.dataset.label;
        var group = part.dataset.group;
        return group && label.indexOf(group) < 0 ? label + ' · ' + group : label;
    }

    function rowsOf(part) {
        return part && part.dataset.rows ? part.dataset.rows.split('\n') : [];
    }

    function imagesOf(part) {
        return part && part.dataset.images ? part.dataset.images.split(',').map(Number) : [];
    }

    function letterOf(node, piece) {
        var body = node.querySelector('.layout-body');
        var size = piece.type === 'LIST_NAME' ? LETTER.heading : LETTER.normal;
        node.style.fontSize = size * CQW_PER_POINT + 'cqw';
        while (size > LETTER.min && body.scrollHeight > body.clientHeight + 1) {
            size -= LETTER.step;
            node.style.fontSize = size * CQW_PER_POINT + 'cqw';
        }
        node.dataset.points = size;
        node.classList.toggle('cramped', body.scrollHeight > body.clientHeight + 1);
    }

    function remember() {
        history.push(JSON.stringify(pieces));
        if (history.length > 100) {
            history.shift();
        }
    }

    function say(text, danger) {
        message.textContent = text;
        message.classList.toggle('text-danger', Boolean(danger));
        message.classList.toggle('text-muted', !danger);
    }

    function overlaps(a, b) {
        return a.x < b.x + b.width && b.x < a.x + a.width && a.y < b.y + b.height && b.y < a.y + a.height;
    }

    function isCovered(piece) {
        return pieces.some(function (other) {
            return other !== piece && overlaps(piece, other);
        });
    }

    function place(node, piece) {
        node.style.left = piece.x / PAGE.width * 100 + '%';
        node.style.top = piece.y / PAGE.height * 100 + '%';
        node.style.width = piece.width / PAGE.width * 100 + '%';
        node.style.height = piece.height / PAGE.height * 100 + '%';
    }

    function line(className, text) {
        var node = document.createElement('div');
        node.className = className;
        node.textContent = text;
        return node;
    }

    function tableRow(values) {
        var row = line('layout-row', '');
        values.forEach(function (value) {
            row.appendChild(line('', value));
        });
        return row;
    }

    function draw(piece, index) {
        var part = partOf(piece);
        var node = document.createElement('div');
        node.className = 'layout-piece';
        node.dataset.index = index;
        node.tabIndex = 0;
        node.setAttribute('role', 'button');
        node.setAttribute('aria-label', nameOf(piece));
        node.classList.toggle('missing', !part);
        node.classList.toggle('overlapping', isCovered(piece));
        node.classList.toggle('selected', index === selected);
        var body = document.createElement('div');
        body.className = 'layout-body';
        body.appendChild(line('layout-tag', nameOf(piece)));
        var images = imagesOf(part);
        var rows = rowsOf(part);
        if (rows.length) {
            body.appendChild(tableRow(['N.º', 'Descripción', 'Resultado', 'Observaciones']));
        }
        rows.forEach(function (text, i) {
            var row = tableRow([String(i + 1), text]);
            row.classList.toggle('image', images.indexOf(i) >= 0);
            body.appendChild(row);
        });
        node.appendChild(body);
        ['nw', 'ne', 'sw', 'se'].forEach(function (corner) {
            var handle = document.createElement('span');
            handle.className = 'layout-corner';
            handle.dataset.corner = corner;
            node.appendChild(handle);
        });
        place(node, piece);
        return node;
    }

    function showProperties() {
        var piece = pieces[selected];
        properties.classList.toggle('d-none', !piece);
        document.querySelector('[data-nothing]').classList.toggle('d-none', Boolean(piece));
        if (piece) {
            document.querySelector('[data-name]').textContent = nameOf(piece);
            fields.forEach(function (field) {
                field.value = piece[field.dataset.field];
            });
            var node = sheet.children[selected];
            var cramped = node.classList.contains('cramped');
            var letter = document.querySelector('[data-letter]');
            letter.textContent = cramped ? 'No cabe entera: agrande la pieza.'
                : 'Letra aproximada: ' + node.dataset.points.replace('.', ',') + ' puntos';
            letter.classList.toggle('text-danger', cramped);
            letter.classList.toggle('text-muted', !cramped);
        }
    }

    function render() {
        sheet.replaceChildren.apply(sheet, pieces.map(draw));
        pieces.forEach(function (piece, index) {
            letterOf(sheet.children[index], piece);
        });
        parts.forEach(function (part) {
            part.classList.toggle('placed', pieces.some(function (piece) {
                return partOf(piece) === part;
            }));
        });
        undo.disabled = history.length === 0;
        showProperties();
    }

    function focusSelected() {
        var node = sheet.children[selected];
        if (node) {
            node.focus({ preventScroll: true });
        }
    }

    function select(index) {
        selected = index;
        Array.from(sheet.children).forEach(function (node, i) {
            node.classList.toggle('selected', i === index);
        });
        showProperties();
    }

    function pieceFrom(part, x, y, width, height) {
        return {
            type: part.dataset.type,
            phase: part.dataset.phase || null,
            code: part.dataset.code || null,
            page: 1,
            x: x,
            y: y,
            width: width || Number(part.dataset.width),
            height: height || Number(part.dataset.height)
        };
    }

    function add(part, x, y, width, height) {
        if (pieces.length >= MAX_PIECES) {
            say('La hoja no admite más de ' + MAX_PIECES + ' piezas.', true);
            return false;
        }
        remember();
        var piece = pieceFrom(part, x, y, width, height);
        piece.x = clamp(piece.x, 0, PAGE.width - piece.width);
        piece.y = clamp(piece.y, 0, PAGE.height - piece.height);
        pieces.push(piece);
        selected = pieces.length - 1;
        say('');
        render();
        focusSelected();
        return true;
    }

    function freePlace(part, scale) {
        var piece = pieceFrom(part, 0, 0);
        piece.width = Math.max(MIN, Math.floor(piece.width * scale / GRID) * GRID);
        piece.height = scale === 1 ? piece.height : Math.max(MIN, Math.floor(piece.height * scale / GRID) * GRID);
        for (var y = MARGIN; y + piece.height <= PAGE.height - MARGIN; y += GRID) {
            for (var x = MARGIN; x + piece.width <= PAGE.width - MARGIN; x += GRID) {
                piece.x = x;
                piece.y = y;
                if (!isCovered(piece)) {
                    return piece;
                }
            }
        }
        return null;
    }

    function addInFreePlace(part) {
        var place = [1, 0.75, 0.5, 0.35, 0.25].reduce(function (found, scale) {
            return found || freePlace(part, scale);
        }, null);
        if (place) {
            add(part, place.x, place.y, place.width, place.height);
        } else {
            say('No queda un hueco libre. Reduzca o quite otra pieza, o use el diseño automático.', true);
        }
    }

    function remove() {
        if (!pieces[selected]) {
            return;
        }
        remember();
        pieces.splice(selected, 1);
        selected = -1;
        render();
    }

    function track(event, move, end) {
        var pointer = event.pointerId;

        function onMove(moveEvent) {
            if (moveEvent.pointerId === pointer) {
                move(moveEvent);
            }
        }

        function onEnd(endEvent) {
            if (endEvent.pointerId !== pointer) {
                return;
            }
            document.removeEventListener('pointermove', onMove);
            document.removeEventListener('pointerup', onEnd);
            document.removeEventListener('pointercancel', onEnd);
            end(endEvent);
        }

        document.addEventListener('pointermove', onMove);
        document.addEventListener('pointerup', onEnd);
        document.addEventListener('pointercancel', onEnd);
    }

    function moved(origin, dx, dy) {
        return {
            x: round(clamp(fit(origin.x + dx), 0, PAGE.width - origin.width)),
            y: round(clamp(fit(origin.y + dy), 0, PAGE.height - origin.height))
        };
    }

    function resized(origin, corner, dx, dy) {
        var left = origin.x;
        var top = origin.y;
        var right = origin.x + origin.width;
        var bottom = origin.y + origin.height;
        if (corner.indexOf('w') >= 0) {
            left = clamp(fit(left + dx), 0, right - MIN);
        } else {
            right = clamp(fit(right + dx), left + MIN, PAGE.width);
        }
        if (corner.indexOf('n') >= 0) {
            top = clamp(fit(top + dy), 0, bottom - MIN);
        } else {
            bottom = clamp(fit(bottom + dy), top + MIN, PAGE.height);
        }
        return { x: round(left), y: round(top), width: round(right - left), height: round(bottom - top) };
    }

    sheet.addEventListener('pointerdown', function (event) {
        if (event.button !== 0) {
            return;
        }
        var node = event.target.closest('.layout-piece');
        if (!node) {
            select(-1);
            return;
        }
        var corner = event.target.dataset.corner;
        event.preventDefault();
        select(Number(node.dataset.index));
        node.focus({ preventScroll: true });
        var piece = pieces[selected];
        var origin = Object.assign({}, piece);
        var before = JSON.stringify(pieces);
        var scale = millimetres();
        var startY = event.clientY + window.scrollY;
        track(event, function (moveEvent) {
            var dx = (moveEvent.clientX - event.clientX) * scale;
            var dy = (moveEvent.clientY + window.scrollY - startY) * scale;
            Object.assign(piece, corner ? resized(origin, corner, dx, dy) : moved(origin, dx, dy));
            place(node, piece);
            letterOf(node, piece);
            showProperties();
        }, function () {
            if (JSON.stringify(pieces) !== before) {
                history.push(before);
                render();
                focusSelected();
            }
        });
    });

    sheet.addEventListener('focusin', function (event) {
        var node = event.target.closest('.layout-piece');
        if (node && Number(node.dataset.index) !== selected) {
            select(Number(node.dataset.index));
        }
    });

    sheet.addEventListener('keydown', function (event) {
        var piece = pieces[selected];
        var arrow = { ArrowLeft: [-1, 0], ArrowRight: [1, 0], ArrowUp: [0, -1], ArrowDown: [0, 1] }[event.key];
        if (!piece) {
            return;
        }
        if (event.key === 'Delete' || event.key === 'Backspace') {
            event.preventDefault();
            remove();
        } else if (arrow) {
            event.preventDefault();
            var step = event.shiftKey ? GRID : 1;
            remember();
            piece.x = round(clamp(piece.x + arrow[0] * step, 0, PAGE.width - piece.width));
            piece.y = round(clamp(piece.y + arrow[1] * step, 0, PAGE.height - piece.height));
            render();
            focusSelected();
        }
    });

    function createGhost(part) {
        var ghost = line('layout-ghost', part.dataset.label);
        ghost.style.width = Number(part.dataset.width) / millimetres() + 'px';
        ghost.style.height = Number(part.dataset.height) / millimetres() + 'px';
        document.body.appendChild(ghost);
        return ghost;
    }

    function drop(part, event) {
        var box = sheet.getBoundingClientRect();
        if (event.type === 'pointerup' && event.clientX >= box.left && event.clientX <= box.right
                && event.clientY >= box.top && event.clientY <= box.bottom) {
            add(part, fit((event.clientX - 10 - box.left) * millimetres()),
                fit((event.clientY - 10 - box.top) * millimetres()));
        }
    }

    parts.forEach(function (part) {
        var dragged = false;
        part.addEventListener('pointerdown', function (event) {
            dragged = false;
            if (event.button !== 0 || event.pointerType === 'touch') {
                return;
            }
            var ghost = null;
            track(event, function (moveEvent) {
                if (!ghost && Math.hypot(moveEvent.clientX - event.clientX, moveEvent.clientY - event.clientY) < 5) {
                    return;
                }
                if (!ghost) {
                    dragged = true;
                    ghost = createGhost(part);
                }
                ghost.style.left = moveEvent.clientX - 10 + 'px';
                ghost.style.top = moveEvent.clientY - 10 + 'px';
            }, function (endEvent) {
                if (ghost) {
                    ghost.remove();
                    drop(part, endEvent);
                }
            });
        });
        part.addEventListener('click', function (event) {
            if (dragged && event.detail !== 0) {
                dragged = false;
                return;
            }
            addInFreePlace(part);
        });
    });

    fields.forEach(function (field) {
        field.addEventListener('change', function () {
            var piece = pieces[selected];
            var name = field.dataset.field;
            var value = parseFloat(field.value);
            if (piece && !isNaN(value)) {
                var other = { x: 'width', width: 'x', y: 'height', height: 'y' }[name];
                var limit = name === 'x' || name === 'width' ? PAGE.width : PAGE.height;
                remember();
                piece[name] = round(clamp(value, name === 'x' || name === 'y' ? 0 : MIN, limit - piece[other]));
            }
            render();
        });
    });

    function ofTypes(types) {
        return parts.filter(function (part) {
            return types.indexOf(part.dataset.type) >= 0;
        });
    }

    function neededHeight(part, width, size) {
        var scale = size / LETTER.normal;
        var row = (LINE + ROW_PADDING) * scale;
        if (part.dataset.type === 'PHASE_TABLE') {
            var images = imagesOf(part);
            var perLine = Math.max(1, width * 0.42 / (CHARACTER * scale));
            return rowsOf(part).reduce(function (sum, text, i) {
                return sum + (images.indexOf(i) >= 0 ? IMAGE_ROW * scale
                    : row + LINE * scale * (Math.ceil(text.length / perLine) - 1));
            }, 2 * row + 3);
        }
        return Math.max(MIN, part.dataset.type === 'ELEMENT_TABLE' ? 6 * row + 3 : 2 * LINE * scale + 2);
    }

    function neededHeights(blocks, width, available) {
        for (var size = LETTER.normal; size > LETTER.min; size -= LETTER.step) {
            var needs = blocks.map(function (part) {
                return neededHeight(part, width, size);
            });
            if (sum(needs) <= available) {
                return needs;
            }
        }
        return blocks.map(function (part) {
            return neededHeight(part, width, LETTER.min);
        });
    }

    function sum(values) {
        return values.reduce(function (total, value) {
            return total + value;
        }, 0);
    }

    function down(value) {
        return Math.floor(value * 10) / 10;
    }

    function automatic() {
        var usable = PAGE.width - 2 * MARGIN;
        var bottom = PAGE.height - MARGIN;
        var result = [];
        var y = MARGIN;
        ofTypes(['LIST_NAME']).forEach(function (part) {
            result.push(pieceFrom(part, MARGIN, y, usable, 10));
            y += 12;
        });
        var headers = ofTypes(['HEADER']);
        if (headers.length) {
            var columns = headers.length > 24 ? 4 : headers.length > 12 ? 3 : 2;
            var lines = Math.ceil(headers.length / columns);
            var lineHeight = down(Math.min(8, Math.max(MIN, 80 / lines)));
            headers.forEach(function (part, index) {
                result.push(pieceFrom(part, round(MARGIN + index % columns * usable / columns),
                    round(y + Math.floor(index / columns) * lineHeight), down(usable / columns), lineHeight));
            });
            y = round(y + lines * lineHeight + 2);
        }
        var blocks = ofTypes(['PHASE_TABLE', 'ELEMENT_TABLE', 'PHASE_OBSERVATIONS']);
        if (blocks.length) {
            var available = bottom - y;
            var needs = neededHeights(blocks, usable, available);
            var total = sum(needs);
            var free = available - blocks.length * MIN;
            blocks.forEach(function (part, index) {
                var share = total <= available ? needs[index] * available / total
                    : MIN + Math.max(0, free) * needs[index] / total;
                result.push(pieceFrom(part, MARGIN, round(y), usable, down(Math.max(MIN, share - 0.5))));
                y += share;
            });
        }
        var fitting = result.filter(function (piece) {
            return piece.height >= MIN && piece.y + piece.height <= bottom + 0.1;
        }).slice(0, MAX_PIECES);
        return { pieces: fitting, left: result.length - fitting.length };
    }

    document.querySelector('[data-auto]').addEventListener('click', function () {
        if (pieces.length && !window.confirm('Se sustituirá todo lo que hay en la hoja. ¿Continuar?')) {
            return;
        }
        remember();
        var design = automatic();
        pieces = design.pieces;
        selected = -1;
        render();
        var cramped = sheet.querySelectorAll('.cramped').length;
        if (design.left) {
            say('No han cabido ' + design.left + ' partes: siguen en la paleta, sin marcar.', true);
        } else if (cramped) {
            say(cramped + ' partes no caben enteras (en rojo). Quite alguna para dejarles sitio.', true);
        } else {
            say('Cada parte ocupa el mayor tamaño que cabe en la hoja.');
        }
    });

    document.querySelector('[data-clear]').addEventListener('click', function () {
        if (!pieces.length) {
            return;
        }
        remember();
        pieces = [];
        selected = -1;
        say('Hoja vacía. Si la guarda así, la lista se queda sin diseño.');
        render();
    });

    undo.addEventListener('click', function () {
        if (history.length) {
            pieces = JSON.parse(history.pop());
            selected = -1;
            say('');
            render();
        }
    });

    document.querySelector('[data-remove]').addEventListener('click', remove);

    snap.addEventListener('change', function () {
        sheet.classList.toggle('snapping', snap.checked);
    });

    form.addEventListener('submit', function (event) {
        var preview = event.submitter !== null && event.submitter.hasAttribute('data-preview');
        if (preview && !pieces.length) {
            event.preventDefault();
            say('Añada alguna pieza para ver la vista previa.', true);
            return;
        }
        form.elements.content.value = JSON.stringify(pieces);
        sending = !preview;
    });

    window.addEventListener('pageshow', function () {
        sending = false;
    });

    window.addEventListener('beforeunload', function (event) {
        if (!sending && (restored || JSON.stringify(pieces) !== saved)) {
            event.preventDefault();
        }
    });

    render();
}());
