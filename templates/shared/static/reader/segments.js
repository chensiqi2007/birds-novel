document.querySelectorAll('[data-segments]').forEach(group => {
    const buttons = Array.from(group.querySelectorAll('button[aria-controls]'));
    const panels = buttons.map(button => document.getElementById(button.getAttribute('aria-controls')));
    buttons.forEach((button, selected) => button.addEventListener('click', () => {
        buttons.forEach((item, index) => {
            item.setAttribute('aria-pressed', String(index === selected));
            if (panels[index]) panels[index].hidden = index !== selected;
        });
    }));
});
