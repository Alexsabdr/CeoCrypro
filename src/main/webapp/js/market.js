$(function () {
    if ($('[data-price-id]').length === 0) return;

    function formatPrice(raw, digits) {
        if (digits !== undefined) {
            return parseFloat(raw).toFixed(parseInt(digits));
        }
        return parseFloat(raw).toFixed(8).replace(/\.?0+$/, '');
    }

    function markPrice(el, cls) {
        el.removeClass('price-up price-down');
        void el[0].offsetWidth;
        el.addClass(cls);
    }

    function refreshMarket() {
        if (document.hidden) return;

        $.ajax({
            url: appUrl('/market'),
            type: 'GET',
            success: function (prices) {
                $.each(prices, function (i, p) {
                    $('[data-price-id="' + p.id + '"]').each(function () {
                        var el = $(this);
                        var prev = parseFloat(el.attr('data-value'));
                        var next = parseFloat(p.price);

                        el.text(formatPrice(p.price, el.attr('data-digits')));
                        el.attr('data-value', p.price);

                        if (!isNaN(prev) && next !== prev) {
                            markPrice(el, next > prev ? 'price-up' : 'price-down');
                        }
                    });
                });
            }
        });
    }

    setInterval(refreshMarket, 5000);
});
