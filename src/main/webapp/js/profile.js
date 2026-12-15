var AVATAR_TYPES = ['image/jpeg', 'image/png', 'image/webp', 'image/gif'];
var AVATAR_MAX_SIZE = 5 * 1024 * 1024;

$(function () {
    $('#avatar').on('change', function () {
        var file = this.files[0];
        if (!file) return;

        var input = $(this);
        var form = input.closest('form');
        var box = form.find('[data-message]');

        if (AVATAR_TYPES.indexOf(file.type) === -1) {
            showMessage(box, 'Можно загрузить только JPG, PNG, WEBP или GIF', false);
            input.val('');
            return;
        }
        if (file.size > AVATAR_MAX_SIZE) {
            showMessage(box, 'Фото слишком большое (максимум 5 МБ)', false);
            input.val('');
            return;
        }

        var preview = $('#avatar-preview');
        if (!preview.is('img')) {
            var img = $('<img id="avatar-preview" class="avatar avatar-xl" alt="Аватар">');
            preview.replaceWith(img);
            preview = img;
        }
        preview.attr('src', URL.createObjectURL(file));

        showMessage(box, 'Загружаем фото…', true);
        form.trigger('submit');
    });
});
