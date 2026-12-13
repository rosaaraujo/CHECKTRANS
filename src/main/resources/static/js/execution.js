(function () {
    'use strict';

    function currentAnswer(cell) {
        var stored = cell.querySelector('.answer-value');
        if (stored) {
            return stored.getAttribute('data-answer') || '';
        }
        var select = cell.querySelector('select.answer');
        if (select) {
            return select.value;
        }
        var checked = cell.querySelector('input.answer:checked');
        return checked ? checked.value : '';
    }

    function updateSummary() {
        var counts = { SI: 0, NO: 0, NA: 0, list: 0, pending: 0 };
        document.querySelectorAll('.answer-cell').forEach(function (cell) {
            var answer = currentAnswer(cell);
            if (!answer) {
                counts.pending++;
            } else if (answer === 'SI' || answer === 'NO' || answer === 'NA') {
                counts[answer]++;
            } else {
                counts.list++;
            }
        });
        document.querySelectorAll('.pending-items').forEach(function (element) {
            counts.pending += Number(element.getAttribute('data-pending'));
        });
        document.getElementById('countSi').textContent = counts.SI;
        document.getElementById('countNo').textContent = counts.NO;
        document.getElementById('countNa').textContent = counts.NA;
        document.getElementById('countList').textContent = counts.list;
        document.getElementById('countPending').textContent = counts.pending;
    }

    document.addEventListener('change', function (event) {
        if (event.target.classList.contains('answer')) {
            updateSummary();
        }
    });
    updateSummary();
})();
