$(function () {
    var tabs = $('.tab[data-tab]');
    tabs.on('click', function () {
        var tab = $(this);
        tabs.removeClass('active');
        tab.addClass('active');
        $('[data-panel]').each(function () {
            $(this).prop('hidden', $(this).attr('data-panel') !== tab.attr('data-tab'));
        });
    });

    var spark = $('#spark');
    if (spark.length === 0) return;

    function drawSpark() {
        if (document.hidden) return;

        $.ajax({
            url: appUrl('/prices/history?coinId=' + spark.attr('data-coin-id')),
            type: 'GET',
            success: function (points) {
                if (points.length < 2) return;

                var prices = $.map(points, function (p) {
                    return parseFloat(p.price);
                });
                var min = Math.min.apply(null, prices);
                var max = Math.max.apply(null, prices);
                var range = (max - min) || 1;

                var coords = $.map(prices, function (price, i) {
                    var x = i / (prices.length - 1) * 300;
                    var y = 66 - (price - min) / range * 62;
                    return x.toFixed(1) + ',' + y.toFixed(1);
                }).join(' ');

                var color = prices[prices.length - 1] >= prices[0] ? '#20b26c' : '#ef454a';
                spark.html('<polyline points="' + coords + '" fill="none" stroke="' + color
                    + '" stroke-width="2" vector-effect="non-scaling-stroke" />');
            }
        });
    }

    drawSpark();
    setInterval(drawSpark, 5000);
});
