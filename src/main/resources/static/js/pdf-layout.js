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
    var FIXED = ['TEXT', 'LINE', 'BOX', 'IMAGE'];
    var DEFAULT_COLOR = '#1e3c78';
    var TEXT_COLOR = '#222222';
    var NEW_TEXT = 'Escriba aquí su texto';
    var parts = Array.from(document.querySelectorAll('[data-part]'));
    var message = document.querySelector('[data-layout-message]');
    var snap = document.querySelector('[data-snap]');
    var undo = document.querySelector('[data-undo]');
    var properties = document.querySelector('[data-properties]');
    var fields = Array.from(document.querySelectorAll('[data-field]'));
    var pieces = read(form.elements.content.value);
    var styles = Array.from(document.querySelectorAll('[data-style]'));
    var textField = document.querySelector('[data-text]');
    var imageFile = document.querySelector('[data-image-file]');
    var imagePlace = null;
    var writing = false;
    var saved = JSON.stringify(pieces);
    var restored = document.querySelector('[data-layout-error], [data-layout-unsaved]') !== null;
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

    function isFixed(piece) {
        return FIXED.indexOf(piece.type) >= 0;
    }

    function isShape(piece) {
        return piece.type === 'LINE' || piece.type === 'BOX';
    }

    function styleOf(piece) {
        return piece.style || {};
    }

    function accepts(piece, name) {
        var type = piece.type;
        return {
            text: type === 'TEXT',
            size: !isShape(piece) && type !== 'IMAGE',
            bold: !isShape(piece) && type !== 'IMAGE',
            align: !isShape(piece),
            color: type !== 'IMAGE',
            background: type !== 'LINE',
            border: true,
            label: !isFixed(piece) && type !== 'LIST_NAME'
        }[name];
    }

    function largestLetter(piece) {
        return styleOf(piece).size || (piece.type === 'LIST_NAME' ? LETTER.heading : LETTER.normal);
    }

    function partOf(piece) {
        return parts.find(function (part) {
            if (isFixed(piece)) {
                return part.dataset.type === piece.type;
            }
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
        var size = largestLetter(piece);
        if (isShape(piece) || piece.type === 'IMAGE') {
            return;
        }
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
            return other !== piece && !isShape(piece) && !isShape(other) && overlaps(piece, other);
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

    function stroke(piece) {
        var node = line('layout-stroke', '');
        var horizontal = piece.width >= piece.height;
        var points = styleOf(piece).border === undefined ? 1 : styleOf(piece).border;
        var thickness = Math.max(points * CQW_PER_POINT, 0.12) + 'cqw';
        node.style.backgroundColor = points ? styleOf(piece).color || DEFAULT_COLOR : 'transparent';
        node.style.left = horizontal ? 0 : '50%';
        node.style.top = horizontal ? '50%' : 0;
        node.style.width = horizontal ? '100%' : thickness;
        node.style.height = horizontal ? thickness : '100%';
        node.style.transform = horizontal ? 'translateY(-50%)' : 'translateX(-50%)';
        return node;
    }

    function dress(node, piece) {
        var style = styleOf(piece);
        var points = style.border === undefined ? (piece.type === 'BOX' ? 1 : 0) : style.border;
        node.classList.toggle('colored', Boolean(style.color));
        node.classList.toggle('plain', piece.type === 'TEXT' || piece.type === 'LIST_NAME' || style.label === false);
        node.classList.toggle('box', piece.type === 'BOX');
        node.classList.toggle('line', piece.type === 'LINE');
        node.classList.toggle('image', piece.type === 'IMAGE');
        var heading = piece.type === 'LIST_NAME';
        node.style.color = style.color || (heading ? DEFAULT_COLOR : '');
        node.style.fontWeight = (style.bold === undefined ? heading : style.bold) ? 'bold' : 'normal';
        node.style.textAlign = style.align ? style.align.toLowerCase() : 'left';
        if (piece.type !== 'LINE') {
            node.style.backgroundColor = style.background || '';
            node.style.border = points ? points * CQW_PER_POINT + 'cqw solid ' + (style.color || DEFAULT_COLOR) : '';
        }
    }

    function fixedBody(piece) {
        if (piece.type === 'LINE') {
            return stroke(piece);
        }
        var body = document.createElement('div');
        body.className = 'layout-body';
        if (piece.type === 'TEXT') {
            body.appendChild(line('layout-tag', piece.text || ''));
        } else if (piece.type === 'IMAGE') {
            var image = document.createElement('img');
            image.src = imageFile.dataset.url + '/' + encodeURIComponent(piece.code);
            image.alt = 'Imagen';
            image.style.objectPosition = { CENTER: 'center top', RIGHT: 'right top' }[styleOf(piece).align] || 'left top';
            body.appendChild(image);
        }
        return body;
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
        node.appendChild(isFixed(piece) ? fixedBody(piece) : body);
        dress(node, piece);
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
            showStyle(piece);
            var node = sheet.children[selected];
            var cramped = node.classList.contains('cramped');
            var letter = document.querySelector('[data-letter]');
            letter.textContent = isShape(piece) || piece.type === 'IMAGE' ? '' : cramped ? 'No cabe entera: agrande la pieza.'
                : 'Letra aproximada: ' + node.dataset.points.replace('.', ',') + ' puntos';
            letter.classList.toggle('text-danger', cramped);
            letter.classList.toggle('text-muted', !cramped);
        }
    }

    function showStyle(piece) {
        var style = styleOf(piece);
        document.querySelectorAll('[data-only]').forEach(function (group) {
            group.classList.toggle('d-none', !accepts(piece, group.dataset.only));
        });
        document.querySelector('[data-border-name]').textContent = piece.type === 'LINE' ? 'Grosor' : 'Borde';
        if (document.activeElement !== textField) {
            textField.value = piece.text || '';
        }
        styles.forEach(function (field) {
            var name = field.dataset.style;
            if (name === 'bold') {
                field.checked = style.bold === undefined ? piece.type === 'LIST_NAME' : style.bold;
            } else if (name === 'label') {
                field.checked = style.label !== false;
            } else if (name === 'color') {
                field.value = style.color || (isShape(piece) || piece.type === 'LIST_NAME' ? DEFAULT_COLOR : TEXT_COLOR);
            } else if (name === 'background') {
                field.value = style.background || '#ffffff';
            } else if (name === 'border') {
                field.value = String(style.border === undefined ? (isShape(piece) ? 1 : 0) : style.border);
            } else if (name === 'size') {
                field.value = largestLetter(piece);
            } else {
                field.value = style.align || '';
            }
        });
        document.querySelectorAll('[data-reset]').forEach(function (button) {
            button.disabled = !style[button.dataset.reset];
        });
    }

    function setStyle(name, value) {
        var piece = pieces[selected];
        if (!piece) {
            return;
        }
        remember();
        var style = Object.assign({}, piece.style);
        if (value === null) {
            delete style[name];
        } else {
            style[name] = value;
        }
        if (Object.keys(style).length) {
            piece.style = style;
        } else {
            delete piece.style;
        }
        render();
    }

    function render() {
        sheet.replaceChildren.apply(sheet, pieces.map(draw));
        pieces.forEach(function (piece, index) {
            letterOf(sheet.children[index], piece);
        });
        parts.forEach(function (part) {
            part.classList.toggle('placed', pieces.some(function (piece) {
                return !isFixed(piece) && partOf(piece) === part;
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
        var piece = {
            type: part.dataset.type,
            phase: part.dataset.phase || null,
            code: part.dataset.code || null,
            page: 1,
            x: x,
            y: y,
            width: width || Number(part.dataset.width),
            height: height || Number(part.dataset.height)
        };
        if (piece.type === 'TEXT') {
            piece.text = NEW_TEXT;
        }
        return piece;
    }

    function add(part, x, y, width, height, image) {
        if (part.dataset.type === 'IMAGE' && !image) {
            imagePlace = { part: part, x: x, y: y, width: width, height: height };
            imageFile.value = '';
            imageFile.click();
            return true;
        }
        if (pieces.length >= MAX_PIECES) {
            say('La hoja no admite más de ' + MAX_PIECES + ' piezas.', true);
            return false;
        }
        remember();
        var piece = pieceFrom(part, x, y, width, height);
        piece.code = image ? String(image) : piece.code;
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

    function leaveFields() {
        if (properties.contains(document.activeElement)) {
            document.activeElement.blur();
        }
    }

    sheet.addEventListener('pointerdown', function (event) {
        if (event.button !== 0) {
            return;
        }
        var node = event.target.closest('.layout-piece');
        if (!node) {
            leaveFields();
            select(-1);
            return;
        }
        var corner = event.target.dataset.corner;
        event.preventDefault();
        var index = Number(node.dataset.index);
        leaveFields();
        node = sheet.children[index];
        select(index);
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

    function upload(file) {
        var place = imagePlace;
        var data = new FormData();
        data.append('file', file);
        say('Subiendo la imagen…');
        fetch(imageFile.dataset.url, {
            method: 'POST',
            headers: { 'X-CSRF-TOKEN': form.elements._csrf.value },
            body: data
        }).then(function (response) {
            var type = response.headers.get('content-type') || '';
            if (type.indexOf('application/json') < 0) {
                throw new Error('No se ha podido subir la imagen. Recargue la página y pruebe otra vez.');
            }
            return response.json();
        }).then(function (image) {
            if (!image.id) {
                throw new Error(image.error);
            }
            var width = place.width || Number(place.part.dataset.width);
            var height = place.height || Number(place.part.dataset.height);
            var scale = Math.min(width / image.width, height / image.height);
            add(place.part, place.x, place.y, Math.max(MIN, round(image.width * scale + 2.4)),
                Math.max(MIN, round(image.height * scale + 2.4)), image.id);
        }).catch(function (error) {
            say(error instanceof TypeError ? 'No hay conexión: la imagen no se ha subido.' : error.message, true);
        });
    }

    imageFile.addEventListener('change', function () {
        var file = imageFile.files[0];
        if (!file) {
            return;
        }
        if (file.size > 5 * 1024 * 1024) {
            say('La imagen no puede ocupar más de 5 MB.', true);
            return;
        }
        upload(file);
    });

    styles.forEach(function (field) {
        field.addEventListener('change', function () {
            var name = field.dataset.style;
            if (name === 'bold') {
                setStyle(name, field.checked);
            } else if (name === 'label') {
                setStyle(name, field.checked ? null : false);
            } else if (name === 'size') {
                var size = parseFloat(field.value);
                setStyle(name, isNaN(size) ? null : clamp(Math.round(size * 2) / 2, LETTER.min, 40));
            } else if (name === 'border') {
                setStyle(name, parseFloat(field.value));
            } else {
                setStyle(name, field.value || null);
            }
        });
    });

    document.querySelectorAll('[data-reset]').forEach(function (button) {
        button.addEventListener('click', function () {
            setStyle(button.dataset.reset, null);
        });
    });

    textField.addEventListener('focus', function () {
        writing = false;
        if (textField.value === NEW_TEXT) {
            textField.select();
        }
    });

    textField.addEventListener('input', function () {
        var node = sheet.children[selected];
        var piece = pieces[selected];
        if (node && piece.type === 'TEXT') {
            if (!writing) {
                remember();
                undo.disabled = false;
                writing = true;
            }
            piece.text = textField.value;
            node.querySelector('.layout-tag').textContent = textField.value;
            letterOf(node, piece);
        }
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
        if (pieces.length && !window.confirm('Se sustituirá todo lo que hay en la hoja, también los textos y las imágenes. ¿Continuar?')) {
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
