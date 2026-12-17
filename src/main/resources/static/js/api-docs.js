document.addEventListener('DOMContentLoaded', function () {
    var container = document.getElementById('api-docs');
    var labels = {
        'Authorize': 'Poner la clave',
        'Authorized': 'Clave puesta',
        'Available authorizations': 'Clave de la API',
        'Logout': 'Quitar',
        'Close': 'Cerrar',
        'Try it out': 'Probar',
        'Cancel': 'Cancelar',
        'Execute': 'Enviar',
        'Clear': 'Limpiar',
        'Download': 'Descargar',
        'Download file': 'Descargar archivo',
        'Parameters': 'Par\u00e1metros',
        'No parameters': 'Sin par\u00e1metros',
        'Name': 'Nombre',
        'Name:': 'Nombre:',
        'In:': 'En:',
        'Value:': 'Valor:',
        'Description': 'Descripci\u00f3n',
        'Request body': 'Cuerpo de la petici\u00f3n',
        'Examples:': 'Ejemplos:',
        'Example Value': 'Ejemplo',
        'Example': 'Ejemplo',
        'Schema': 'Campos',
        'Schemas': 'Datos',
        'Model': 'Campos',
        'Responses': 'Respuestas',
        'Code': 'C\u00f3digo',
        'Details': 'Detalle',
        'Links': 'Enlaces',
        'No links': 'Sin enlaces',
        'Media type': 'Formato',
        'Controls': 'Cambia la cabecera',
        'Default value': 'Por defecto',
        'Enum:': 'Valores:',
        'maxLength': 'm\u00e1x. caracteres',
        'nullable': 'admite null',
        'description:': '',
        'header.': '',
        'Please correct the following validation errors and try again.': 'Corrige estos datos y vuelve a enviarlo.',
        'Headers:': 'Cabeceras:',
        'Type': 'Tipo',
        'Request URL': 'Direcci\u00f3n',
        'Server response': 'Respuesta del servidor',
        'Response body': 'Contenido',
        'Response headers': 'Cabeceras',
        'Loading...': 'Cargando\u2026'
    };

    function translate(root) {
        var walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
        var node = walker.nextNode();
        while (node) {
            var text = node.nodeValue.trim();
            if (Object.prototype.hasOwnProperty.call(labels, text)
                    && !node.parentElement.closest('pre, code, .markdown, textarea')) {
                node.nodeValue = node.nodeValue.replace(text, labels[text]);
            } else if (text.endsWith('Required field is not provided.')) {
                node.nodeValue = text.replace('For ', 'En ')
                    .replace('Required field is not provided.', 'es obligatorio.');
            }
            node = walker.nextNode();
        }
    }

    function fail() {
        container.textContent = 'No se ha podido cargar la documentaci\u00f3n. Recarga la p\u00e1gina.';
    }

    fetch(container.dataset.definition)
        .then(function (response) {
            if (!response.ok || response.redirected) {
                throw new Error('definition');
            }
            return response.json();
        })
        .then(function (definition) {
            new MutationObserver(function () {
                translate(container);
            }).observe(container, {childList: true, subtree: true, characterData: true});
            SwaggerUIBundle({
                spec: definition,
                domNode: container,
                supportedSubmitMethods: ['get'],
                persistAuthorization: false,
                validatorUrl: null,
                docExpansion: 'list',
                defaultModelsExpandDepth: -1,
                defaultModelExpandDepth: 3,
                deepLinking: true
            });
        })
        .catch(fail);
});
