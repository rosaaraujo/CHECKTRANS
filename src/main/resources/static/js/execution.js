(function () {
    'use strict';

    function currentAnswer(cell) {
        var stored = cell.querySelector('.answer-value');
        if (stored) {
            return stored.getAttribute('data-answer') || '';
        }
        var field = cell.querySelector('select.answer, input.answer:not([type="radio"])');
        if (field) {
            return field.value;
        }
        var checked = cell.querySelector('input.answer:checked');
        return checked ? checked.value : '';
    }

    function updateSummary() {
        var counts = { SI: 0, NO: 0, NA: 0, other: 0, pending: 0 };
        document.querySelectorAll('.answer-cell').forEach(function (cell) {
            var answer = currentAnswer(cell);
            if (!answer) {
                counts.pending++;
            } else if (cell.getAttribute('data-yes-no') === 'true') {
                counts[answer]++;
            } else {
                counts.other++;
            }
        });
        document.querySelectorAll('.pending-items').forEach(function (element) {
            counts.pending += Number(element.getAttribute('data-pending'));
        });
        document.getElementById('countSi').textContent = counts.SI;
        document.getElementById('countNo').textContent = counts.NO;
        document.getElementById('countNa').textContent = counts.NA;
        document.getElementById('countOther').textContent = counts.other;
        document.getElementById('countPending').textContent = counts.pending;
    }

    function hasData(unit) {
        return Array.from(unit.querySelectorAll('input, select')).some(function (field) {
            return field.value !== '';
        });
    }

    function resizeUnits(input) {
        var element = input.closest('[data-element]');
        var container = element.querySelector('[data-units]');
        var units = Array.from(container.querySelectorAll('[data-unit]'));
        var wanted = Math.min(Math.max(parseInt(input.value, 10) || 0, 0), 100);
        var extra = units.slice(wanted);
        if (extra.some(hasData) && !window.confirm('Se perderán los datos de los últimos elementos. ¿Continuar?')) {
            input.value = units.length;
            return;
        }
        extra.forEach(function (unit) {
            unit.remove();
        });
        var template = element.querySelector('[data-unit-template]');
        for (var index = units.length; index < wanted; index++) {
            var unit = template.content.firstElementChild.cloneNode(true);
            unit.querySelectorAll('[name]').forEach(function (field) {
                field.name = field.name.replace('UNIT', index);
            });
            var title = unit.querySelector('[data-unit-title]');
            title.textContent = title.getAttribute('data-name') + ' ' + (index + 1);
            container.appendChild(unit);
        }
    }

    document.addEventListener('change', function (event) {
        if (event.target.hasAttribute('data-quantity')) {
            resizeUnits(event.target);
        }
        if (event.target.classList.contains('answer')) {
            updateSummary();
        }
    });
    updateSummary();

    document.addEventListener('click', function (event) {
        var toggle = event.target.closest('[data-notes]');
        if (toggle) {
            var cell = toggle.closest('.notes-cell');
            cell.classList.add('open');
            cell.querySelector('textarea').focus();
        }
    });

    window.addEventListener('load', function () {
        var current = document.querySelector('.inspection-card[data-current]');
        if (current && !window.location.hash && window.matchMedia('(max-width: 767.98px)').matches) {
            current.scrollIntoView({ behavior: 'instant', block: 'start' });
        }
    });
})();
