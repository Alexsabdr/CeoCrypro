$(function () {
    var onlyFavorites = $('#only-favorites');

    function applyFilter() {
        if (onlyFavorites.length === 0) return;
        var visible = 0;
        $('[data-coin-row]').each(function () {
            var row = $(this);
            var show = !onlyFavorites.is(':checked') || row.attr('data-favorite') === 'true';
            row.prop('hidden', !show);
            if (show) visible++;
        });
        $('#no-favorites').prop('hidden', !(onlyFavorites.is(':checked') && visible === 0));
    }

    $('.watch-form').on('submit', function (e) {
        e.preventDefault();
        var form = $(this);
        var button = form.find('.star');
        button.prop('disabled', true);

        $.ajax({
            url: form.attr('action'),
            type: 'POST',
            data: form.serialize(),
            success: function (data) {
                var on = data.data.inWatchlist;
                button.toggleClass('on', on)
                    .text(on ? '★' : '☆')
                    .attr('title', on ? 'Убрать из избранного' : 'Добавить в избранное')
                    .attr('aria-pressed', on);
                form.closest('[data-coin-row]').attr('data-favorite', on);
                showToast(data.message, true);
                applyFilter();
            },
            error: function (xhr) {
                showToast(errorText(xhr), false);
            },
            complete: function () {
                button.prop('disabled', false);
            }
        });
    });

    onlyFavorites.on('change', applyFilter);
});
