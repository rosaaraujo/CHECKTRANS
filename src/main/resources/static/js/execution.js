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

    var MAX_SIDE = 1600;

    var PENDING = 'checktrans.photoPending';
    var UNREADABLE = 'No se puede leer esa imagen';

    function toJpeg(source, width, height) {
        return new Promise(function (resolve, reject) {
            var scale = Math.min(1, MAX_SIDE / Math.max(width, height));
            var canvas = document.createElement('canvas');
            canvas.width = Math.round(width * scale);
            canvas.height = Math.round(height * scale);
            var context = canvas.getContext('2d');
            context.fillStyle = '#fff';
            context.fillRect(0, 0, canvas.width, canvas.height);
            context.drawImage(source, 0, 0, canvas.width, canvas.height);
            canvas.toBlob(function (blob) {
                if (blob) {
                    resolve(blob);
                } else {
                    reject(new Error(UNREADABLE));
                }
            }, 'image/jpeg', 0.8);
        });
    }

    function decode(blob) {
        return new Promise(function (resolve, reject) {
            var url = URL.createObjectURL(blob);
            var image = new Image();
            image.onload = function () {
                URL.revokeObjectURL(url);
                resolve(toJpeg(image, image.naturalWidth, image.naturalHeight));
            };
            image.onerror = function () {
                URL.revokeObjectURL(url);
                reject(new Error(UNREADABLE));
            };
            image.src = url;
        });
    }

    function shrink(file) {
        return file.arrayBuffer().catch(function () {
            throw new Error('El móvil no ha entregado la foto a la página');
        }).then(function (content) {
            if (!content.byteLength) {
                throw new Error('La foto ha llegado vacía');
            }
            var copy = new Blob([content], { type: file.type || 'image/jpeg' });
            return decode(copy).catch(function (error) {
                if (!window.createImageBitmap) {
                    throw error;
                }
                return window.createImageBitmap(copy, { resizeWidth: MAX_SIDE }).then(function (bitmap) {
                    return toJpeg(bitmap, bitmap.width, bitmap.height);
                }, function () {
                    throw error;
                });
            });
        });
    }

    function say(field, text, failed) {
        var message = field.querySelector('[data-field-message]');
        message.textContent = text;
        message.className = 'small mt-1 ' + (failed ? 'text-danger fw-bold' : 'text-muted');
    }

    function send(field, url, body) {
        var token = field.closest('form').querySelector('input[name="_csrf"]').value;
        return fetch(url, { method: 'POST', headers: { 'X-CSRF-TOKEN': token }, body: body })
            .then(function (response) {
                return response.json().catch(function () {
                    throw new Error('No se ha podido guardar. Recargue la página');
                }).then(function (data) {
                    if (!response.ok) {
                        throw new Error(data.error || 'No se ha podido guardar');
                    }
                    return data;
                });
            });
    }

    function showPhoto(field, url) {
        var image = field.querySelector('img');
        if (url) {
            image.src = url;
        } else {
            image.removeAttribute('src');
        }
        field.classList.toggle('has-photo', Boolean(url));
        field.querySelector('.answer').value = url ? 'foto' : '';
        updateSummary();
    }

    function fieldTask(field, task) {
        say(field, '', false);
        field.classList.add('busy');
        task().catch(function (error) {
            say(field, error.message, true);
        }).then(function () {
            field.classList.remove('busy');
        });
    }

    document.addEventListener('change', function (event) {
        var input = event.target;
        var field = input.closest('.photo-field');
        if (!field || input.type !== 'file' || !input.files.length) {
            return;
        }
        var file = input.files[0];
        sessionStorage.removeItem(PENDING);
        fieldTask(field, function () {
            say(field, 'Preparando la foto…', false);
            return shrink(file).then(function (blob) {
                input.value = '';
                say(field, 'Subiendo la foto…', false);
                var body = new FormData();
                body.append('file', blob, 'foto.jpg');
                return send(field, field.dataset.photoUrl, body);
            }).then(function (data) {
                showPhoto(field, data.url);
                say(field, 'Foto guardada', false);
            }).finally(function () {
                input.value = '';
            });
        });
    });

    document.addEventListener('click', function (event) {
        var view = event.target.closest('[data-photo-view]');
        if (view) {
            var modal = document.getElementById('photoModal');
            modal.querySelector('img').src = view.querySelector('img').src;
            window.bootstrap.Modal.getOrCreateInstance(modal).show();
        }
        var remove = event.target.closest('[data-photo-remove]');
        if (remove && window.confirm('¿Quitar la foto?')) {
            var field = remove.closest('.photo-field');
            fieldTask(field, function () {
                return send(field, field.dataset.photoUrl + '/delete').then(function () {
                    showPhoto(field, null);
                });
            });
        }
    });

    document.addEventListener('click', function (event) {
        var field = event.target.closest('.photo-field');
        if (field && event.target.type === 'file') {
            sessionStorage.setItem(PENDING, field.dataset.photoUrl);
        }
    });

    document.addEventListener('cancel', function (event) {
        if (event.target.type === 'file') {
            sessionStorage.removeItem(PENDING);
        }
    }, true);

    var LOCATION_ERRORS = {
        1: 'Ha denegado el permiso de ubicación. Actívelo en los ajustes del navegador',
        2: 'No se puede obtener la ubicación. Compruebe que el GPS está activado',
        3: 'La ubicación tarda demasiado. Inténtelo de nuevo, mejor al aire libre'
    };

    function locate() {
        return new Promise(function (resolve, reject) {
            if (!window.isSecureContext || !navigator.geolocation) {
                reject(new Error('La ubicación necesita entrar por una dirección https://'));
                return;
            }
            navigator.geolocation.getCurrentPosition(resolve, function (error) {
                reject(new Error(LOCATION_ERRORS[error.code] || LOCATION_ERRORS[2]));
            }, { enableHighAccuracy: true, timeout: 20000, maximumAge: 0 });
        });
    }

    function showLocation(field, value) {
        var parts = value ? value.split(',') : ['', '', ''];
        field.querySelector('[data-coordinates]').textContent = value ? parts[0] + ', ' + parts[1] : '';
        field.querySelector('[data-accuracy]').textContent = parts[2];
        var map = field.querySelector('[data-map]');
        if (value) {
            map.href = 'https://www.openstreetmap.org/?mlat=' + parts[0] + '&mlon=' + parts[1]
                    + '#map=17/' + parts[0] + '/' + parts[1];
        } else {
            map.removeAttribute('href');
        }
        field.classList.toggle('has-location', Boolean(value));
        field.querySelector('.answer').value = value || '';
        updateSummary();
    }

    document.addEventListener('click', function (event) {
        var take = event.target.closest('[data-location-take]');
        if (take) {
            var field = take.closest('.gps-field');
            fieldTask(field, function () {
                say(field, 'Buscando la ubicación…', false);
                return locate().then(function (position) {
                    var body = new URLSearchParams();
                    body.set('latitude', position.coords.latitude);
                    body.set('longitude', position.coords.longitude);
                    body.set('accuracy', position.coords.accuracy);
                    return send(field, field.dataset.locationUrl, body);
                }).then(function (data) {
                    showLocation(field, data.value);
                    say(field, 'Ubicación guardada', false);
                });
            });
        }
        var remove = event.target.closest('[data-location-remove]');
        if (remove && window.confirm('¿Quitar la ubicación?')) {
            var target = remove.closest('.gps-field');
            fieldTask(target, function () {
                return send(target, target.dataset.locationUrl + '/delete').then(function () {
                    showLocation(target, null);
                });
            });
        }
    });

    document.addEventListener('submit', function (event) {
        var busy = document.querySelector('.busy');
        if (busy) {
            event.preventDefault();
            say(busy, 'Espere a que termine de guardarse', true);
        }
    });

    window.addEventListener('load', function () {
        var pending = sessionStorage.getItem(PENDING);
        sessionStorage.removeItem(PENDING);
        document.querySelectorAll('.photo-field').forEach(function (field) {
            if (field.dataset.photoUrl === pending) {
                say(field, 'La página se ha recargado y la foto no ha llegado. Hágala con la cámara del móvil '
                        + 'y pulse "Elegir foto"', true);
                field.scrollIntoView({ block: 'center' });
            }
        });
    });

    window.addEventListener('load', function () {
        var current = document.querySelector('.inspection-card[data-current]');
        if (current && !current.querySelector('[data-field-message].text-danger') && !window.location.hash && window.matchMedia('(max-width: 767.98px)').matches) {
            current.scrollIntoView({ behavior: 'instant', block: 'start' });
        }
    });
})();
