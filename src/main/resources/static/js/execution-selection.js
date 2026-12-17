(function () {
    'use strict';

    var bar = document.querySelector('[data-selection]');
    if (!bar) {
        return;
    }

    var KEY = 'checktrans-ejecuciones-marcadas';
    var max = Number(bar.dataset.max);
    var total = Number(bar.dataset.total);
    var boxes = Array.from(document.querySelectorAll('[data-select]'));
    var count = bar.querySelector('[data-count]');
    var message = bar.querySelector('[data-message]');
    var pageButton = bar.querySelector('[data-page]');
    var allButton = bar.querySelector('[data-all]');
    var downloadButton = bar.querySelector('[data-download]');
    var clearButton = bar.querySelector('[data-clear-selection]');
    var selected = new Set(read());

    function read() {
        try {
            var ids = JSON.parse(sessionStorage.getItem(KEY));
            return Array.isArray(ids) ? ids.map(String) : [];
        } catch (e) {
            return [];
        }
    }

    function save() {
        try {
            sessionStorage.setItem(KEY, JSON.stringify(Array.from(selected)));
        } catch (e) {
            return;
        }
    }

    function pageIsSelected() {
        return boxes.length > 0 && boxes.every(function (box) {
            return selected.has(box.value);
        });
    }

    function render(text) {
        boxes.forEach(function (box) {
            box.checked = selected.has(box.value);
        });
        count.textContent = selected.size === 1 ? '1 marcada' : selected.size + ' marcadas';
        message.textContent = text || '';
        message.classList.toggle('d-none', !text);
        downloadButton.disabled = selected.size === 0;
        clearButton.disabled = selected.size === 0;
        if (pageButton) {
            pageButton.querySelector('span').textContent = pageIsSelected() ? 'Quitar esta página' : 'Marcar esta página';
        }
    }

    function add(ids) {
        var joined = new Set(selected);
        ids.forEach(function (id) {
            joined.add(String(id));
        });
        if (joined.size > max) {
            render('El Excel admite ' + max + ' ejecuciones como máximo y quedarían ' + joined.size + ' marcadas.');
            return;
        }
        selected = joined;
        save();
        render();
    }

    function remove(ids) {
        ids.forEach(function (id) {
            selected.delete(String(id));
        });
        save();
        render();
    }

    boxes.forEach(function (box) {
        box.addEventListener('change', function () {
            (box.checked ? add : remove)([box.value]);
        });
    });

    if (pageButton) {
        pageButton.addEventListener('click', function () {
            (pageIsSelected() ? remove : add)(boxes.map(function (box) {
                return box.value;
            }));
        });
    }

    if (allButton) {
        allButton.addEventListener('click', function () {
            if (total > max) {
                render('Hay ' + total + ' ejecuciones y el Excel admite ' + max
                        + ' como máximo. Use los filtros para reducirlas.');
                return;
            }
            allButton.disabled = true;
            fetch(allButton.dataset.url, {headers: {Accept: 'application/json'}})
                .then(function (response) {
                    if (!response.ok || response.redirected) {
                        throw new Error();
                    }
                    return response.json();
                })
                .then(add)
                .catch(function () {
                    render('No se han podido marcar. Recargue la página e inténtelo de nuevo.');
                })
                .then(function () {
                    allButton.disabled = false;
                });
        });
    }

    downloadButton.addEventListener('click', function () {
        window.location.href = downloadButton.dataset.url + '?ids=' + Array.from(selected).join(',');
    });

    clearButton.addEventListener('click', function () {
        selected.clear();
        save();
        render();
    });

    window.addEventListener('pageshow', function () {
        selected = new Set(read());
        render();
    });

    render();
}());
