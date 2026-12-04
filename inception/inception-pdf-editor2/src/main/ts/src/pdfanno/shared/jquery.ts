import $ from 'jquery';

declare global {
    interface Window {
        jQuery: typeof $;
        $: typeof $;
    }
}

// Allow JQuery-UI to work
window.jQuery = $;
window.$ = $;

export default $;
