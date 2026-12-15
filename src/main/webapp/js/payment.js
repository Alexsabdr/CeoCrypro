$(function () {
    $('form').each(function () {
        var form = $(this);
        var radios = form.find('input[name="method"]');

        function showMethod() {
            var method = form.find('input[name="method"]:checked').val();
            form.find('.pay-fields').each(function () {
                var block = $(this);
                var active = block.data('method') === method;
                block.prop('hidden', !active);
                block.find('input, select').prop('disabled', !active);
            });
            form.find('.pay-method').each(function () {
                $(this).toggleClass('active', $(this).find('input').is(':checked'));
            });
        }
        if (radios.length > 0) {
            radios.on('change', showMethod);
            showMethod();
        }

        form.find('[name="cardNumber"]').on('input', function () {
            var digits = $(this).val().replace(/\D/g, '').slice(0, 16);
            $(this).val(digits.replace(/(\d{4})(?=\d)/g, '$1 '));
        });

        form.find('[name="cardExpiry"]').on('input', function () {
            var digits = $(this).val().replace(/\D/g, '').slice(0, 4);
            $(this).val(digits.length > 2 ? digits.slice(0, 2) + '/' + digits.slice(2) : digits);
        });

        form.find('[name="cardCvv"]').on('input', function () {
            $(this).val($(this).val().replace(/\D/g, '').slice(0, 3));
        });
    });
});
