/*
 * FOSSGRAM JavaScript plugin runtime.
 *
 * The Inugram-style `inu` prelude. JS plugins are ordinary scripts; this file
 * provides the documented surface on top of one synchronous string bridge
 * (`__inu_host`) and a small set of polyfills QuickJS does not ship (timers,
 * localStorage, URL/URLSearchParams, fetch, crypto.randomUUID).
 *
 * Everything the host returns crosses as JSON. Asynchronous host calls return
 * { async: true, job: N }; the engine later runs __inu_resolve(job, ok, json)
 * and then pumps the promise job queue, so the plugin sees ordinary Promises.
 */

package by.aprelteam.fossgram.plugins.js

internal object InuPrelude {
    const val SOURCE = """
(function (global) {
    'use strict';

    var HOST = global.__inu_host;
    if (typeof HOST !== 'function') {
        throw new Error('FOSSGRAM JavaScript host bridge is missing');
    }

    var pending = Object.create(null);
    var unloadCallbacks = [];
    var appVisibilityCallbacks = [];
    var settingsPage = null;
    var elementCallbacks = Object.create(null);
    var elementSeq = 0;
    var timerSeq = 0;
    var timers = Object.create(null);
    var menuActions = Object.create(null);
    var translationProviders = Object.create(null);
    var textEntities = [];
    var messageListeners = [];
    var screenListeners = [];
    var actionSeq = 0;

    function parse(text) {
        if (text === undefined || text === null || text === '') return undefined;
        try {
            return JSON.parse(text);
        } catch (e) {
            return text;
        }
    }

    function call(op, payload) {
        var raw = HOST(op, JSON.stringify(payload === undefined ? null : payload));
        var res = parse(raw);
        if (res && res.error) throw new Error(res.error);
        if (res && res.async) {
            var job = res.job;
            return new Promise(function (resolve, reject) {
                pending[String(job)] = { resolve: resolve, reject: reject };
            });
        }
        return res ? res.value : undefined;
    }

    global.__inu_resolve = function (job, ok, json) {
        var entry = pending[String(job)];
        if (!entry) return;
        delete pending[String(job)];
        var value = parse(json);
        if (String(ok) === '1') {
            entry.resolve(value);
        } else {
            entry.reject(new Error(value ? String(value) : 'Host call failed'));
        }
    };

    function textOf(value) {
        if (value === undefined || value === null) return '';
        if (typeof value === 'string') return value;
        if (typeof value === 'object') {
            if (typeof value.text === 'string') return value.text;
            if (typeof value.value === 'string') return value.value;
        }
        return String(value);
    }

    function makeAnchor() {
        return {
            openMenu: function (items) {
                var labels = [];
                var callbacks = [];
                var list = items || [];
                for (var i = 0; i < list.length; i++) {
                    var item = list[i];
                    if (item === 'separator') continue;
                    if (!item || typeof item !== 'object') continue;
                    labels.push(textOf(item.text));
                    callbacks.push(typeof item.onClick === 'function' ? item.onClick : null);
                }
                try {
                    call('ui.menu', { items: labels }).then(function (index) {
                        var cb = callbacks[index];
                        if (cb) {
                            try { cb(); } catch (e) { logError(e); }
                        }
                    }, function () {});
                } catch (e) {
                    logError(e);
                }
            }
        };
    }

    function logError(error) {
        try {
            call('log', {
                level: 'error',
                message: error && error.stack ? String(error.stack) : String(error)
            });
        } catch (ignored) {
        }
    }

    // ---------------------------------------------------------------- info

    var info = call('info');
    if (!info) info = { id: '', name: '' };

    // ------------------------------------------------------------ lifecycle

    function disposeOf(remove) {
        var disposed = false;
        return {
            dispose: function () {
                if (disposed) return;
                disposed = true;
                try { remove(); } catch (e) { logError(e); }
            }
        };
    }

    function onUnload(callback) {
        if (typeof callback !== 'function') return disposeOf(function () {});
        unloadCallbacks.push(callback);
        return disposeOf(function () {
            var index = unloadCallbacks.indexOf(callback);
            if (index >= 0) unloadCallbacks.splice(index, 1);
        });
    }

    function onAppVisibilityChange(callback) {
        if (typeof callback !== 'function') return disposeOf(function () {});
        appVisibilityCallbacks.push(callback);
        return disposeOf(function () {
            var index = appVisibilityCallbacks.indexOf(callback);
            if (index >= 0) appVisibilityCallbacks.splice(index, 1);
        });
    }

    global.__inu_unload = function () {
        for (var i = 0; i < unloadCallbacks.length; i++) {
            try {
                var result = unloadCallbacks[i]();
                if (result && typeof result.catch === 'function') result.catch(logError);
            } catch (e) {
                logError(e);
            }
        }
        unloadCallbacks.length = 0;
        appVisibilityCallbacks.length = 0;
        for (var id in timers) {
            try { call('timer.clear', { id: Number(id) }); } catch (ignored) {}
        }
        timers = Object.create(null);
    };

    global.__inu_app_event = function (visibility) {
        for (var i = 0; i < appVisibilityCallbacks.length; i++) {
            try {
                var result = appVisibilityCallbacks[i](visibility);
                if (result && typeof result.catch === 'function') result.catch(logError);
            } catch (e) {
                logError(e);
            }
        }
    };

    // -------------------------------------------------------------- storage

    function parseNumber(value) {
        var n = Number(value);
        return isFinite(n) ? n : 0;
    }

    var localStorage = {
        getItem: function (key) {
            var value = call('storage.get', { key: String(key) });
            return value === undefined || value === null ? null : String(value);
        },
        setItem: function (key, value) {
            call('storage.set', { key: String(key), value: String(value) });
        },
        removeItem: function (key) {
            call('storage.remove', { key: String(key) });
        },
        clear: function () {
            call('storage.clear');
        },
        key: function (index) {
            var value = call('storage.key', { index: parseNumber(index) });
            return value === undefined || value === null ? null : String(value);
        }
    };
    Object.defineProperty(localStorage, 'length', {
        get: function () { return parseNumber(call('storage.length')); }
    });

    // --------------------------------------------------------------- timers

    function setTimeout(fn, delay) {
        if (typeof fn !== 'function') return 0;
        var id = call('timer.set', { delay: parseNumber(delay), repeat: false });
        timers[String(id)] = { fn: fn, args: Array.prototype.slice.call(arguments, 2) };
        return id;
    }

    function setInterval(fn, delay) {
        if (typeof fn !== 'function') return 0;
        var id = call('timer.set', { delay: parseNumber(delay), repeat: true });
        timers[String(id)] = { fn: fn, args: Array.prototype.slice.call(arguments, 2), repeat: true };
        return id;
    }

    function clearTimer(id) {
        delete timers[String(id)];
        try { call('timer.clear', { id: Number(id) }); } catch (ignored) {}
    }

    global.__inu_timer = function (id) {
        var entry = timers[String(id)];
        if (!entry) return;
        try {
            entry.fn.apply(undefined, entry.args);
        } catch (e) {
            logError(e);
        }
        if (!entry.repeat) delete timers[String(id)];
    };

    function queueMicrotask(fn) {
        Promise.resolve().then(fn).catch(logError);
    }

    // ---------------------------------------------------------- URL helpers

    function encodePart(value) {
        return encodeURIComponent(String(value));
    }

    function URLSearchParams(init) {
        this._items = [];
        if (init === undefined || init === null) return;
        if (typeof init === 'string') {
            var text = init.charAt(0) === '?' ? init.substring(1) : init;
            if (!text) return;
            var parts = text.split('&');
            for (var i = 0; i < parts.length; i++) {
                if (!parts[i]) continue;
                var eq = parts[i].indexOf('=');
                var key = eq < 0 ? parts[i] : parts[i].substring(0, eq);
                var value = eq < 0 ? '' : parts[i].substring(eq + 1);
                this._items.push([decodeURIComponent(key.replace(/\+/g, ' ')), decodeURIComponent(value.replace(/\+/g, ' '))]);
            }
            return;
        }
        if (typeof init === 'object') {
            for (var name in init) {
                if (Object.prototype.hasOwnProperty.call(init, name)) this.append(name, init[name]);
            }
        }
    }
    URLSearchParams.prototype.append = function (name, value) {
        this._items.push([String(name), String(value)]);
    };
    URLSearchParams.prototype.set = function (name, value) {
        this.delete(name);
        this.append(name, value);
    };
    URLSearchParams.prototype.get = function (name) {
        for (var i = 0; i < this._items.length; i++) {
            if (this._items[i][0] === String(name)) return this._items[i][1];
        }
        return null;
    };
    URLSearchParams.prototype.getAll = function (name) {
        var out = [];
        for (var i = 0; i < this._items.length; i++) {
            if (this._items[i][0] === String(name)) out.push(this._items[i][1]);
        }
        return out;
    };
    URLSearchParams.prototype.has = function (name) {
        return this.get(name) !== null;
    };
    URLSearchParams.prototype.delete = function (name) {
        var needle = String(name);
        this._items = this._items.filter(function (pair) { return pair[0] !== needle; });
    };
    URLSearchParams.prototype.forEach = function (callback) {
        for (var i = 0; i < this._items.length; i++) callback(this._items[i][1], this._items[i][0]);
    };
    URLSearchParams.prototype.toString = function () {
        var parts = [];
        for (var i = 0; i < this._items.length; i++) {
            parts.push(encodePart(this._items[i][0]) + '=' + encodePart(this._items[i][1]));
        }
        return parts.join('&');
    };

    function URL(input, base) {
        var text = String(input === undefined || input === null ? '' : input);
        if (base && text.charAt(0) === '/') {
            var match = String(base).match(/^([a-z]+:\/\/[^\/]+)/i);
            if (match) text = match[1] + text;
        }
        var scheme = text.match(/^([a-zA-Z][a-zA-Z0-9+.-]*):/);
        this.protocol = scheme ? scheme[1] + ':' : '';
        var rest = scheme ? text.substring(scheme[0].length) : text;
        var authority = '';
        if (rest.substring(0, 2) === '//') {
            rest = rest.substring(2);
            var slash = rest.indexOf('/');
            authority = slash < 0 ? rest : rest.substring(0, slash);
            rest = slash < 0 ? '' : rest.substring(slash);
        }
        var q = rest.indexOf('?');
        var h = rest.indexOf('#');
        var end = rest.length;
        if (q >= 0 && (h < 0 || q < h)) end = q;
        else if (h >= 0) end = h;
        this.pathname = rest.substring(0, end) || '/';
        var search = q >= 0 ? rest.substring(q, h >= 0 ? h : rest.length) : '';
        this.search = search;
        this.hash = h >= 0 ? rest.substring(h) : '';
        this.host = authority;
        this.hostname = authority.split(':')[0];
        var port = authority.indexOf(':') >= 0 ? authority.substring(authority.indexOf(':') + 1) : '';
        this.port = port;
        this.searchParams = new URLSearchParams(search);
        this.href = text;
        if (!this.protocol && base) this.href = String(base) + text;
    }
    URL.prototype.toString = function () { return this.href; };
    URL.prototype.toJSON = function () { return this.href; };

    // ------------------------------------------------------------- network

    function Headers(values) {
        this._values = Object.create(null);
        if (values && typeof values === 'object') {
            for (var key in values) {
                if (!Object.prototype.hasOwnProperty.call(values, key)) continue;
                this._values[String(key).toLowerCase()] = String(values[key]);
            }
        }
    }
    Headers.prototype.get = function (name) {
        var value = this._values[String(name).toLowerCase()];
        return value === undefined ? null : value;
    };
    Headers.prototype.has = function (name) {
        return this._values[String(name).toLowerCase()] !== undefined;
    };
    Headers.prototype.forEach = function (callback) {
        for (var key in this._values) callback(this._values[key], key);
    };

    function headersObject(input) {
        var out = {};
        if (!input) return out;
        if (typeof input.forEach === 'function' && input._values) {
            input.forEach(function (value, key) { out[key] = value; });
            return out;
        }
        if (Array.isArray(input)) {
            for (var i = 0; i < input.length; i++) {
                if (input[i] && input[i].length >= 2) out[String(input[i][0])] = String(input[i][1]);
            }
            return out;
        }
        if (typeof input === 'object') {
            for (var key in input) {
                if (Object.prototype.hasOwnProperty.call(input, key)) out[key] = String(input[key]);
            }
        }
        return out;
    }

    function fetch(input, init) {
        init = init || {};
        var url = typeof input === 'string' ? input : (input && input.url ? String(input.url) : String(input));
        var body = init.body;
        if (body !== undefined && body !== null && typeof body !== 'string') {
            if (typeof body.toString === 'function') body = body.toString();
            else body = String(body);
        }
        return call('fetch', {
            url: url,
            method: init.method || 'GET',
            headers: headersObject(init.headers),
            body: body === undefined || body === null ? null : String(body)
        }).then(function (response) {
            var headers = new Headers(response ? response.headers : null);
            var text = response && response.text !== undefined && response.text !== null ? String(response.text) : '';
            var status = response && response.status !== undefined ? Number(response.status) : 0;
            return {
                ok: status >= 200 && status < 300,
                status: status,
                statusText: response && response.statusText ? String(response.statusText) : '',
                url: response && response.url ? String(response.url) : url,
                headers: headers,
                text: function () { return Promise.resolve(text); },
                json: function () { return Promise.resolve(JSON.parse(text)); },
                clone: function () { return this; }
            };
        });
    }

    // ------------------------------------------------------------- ui/actions

    function element(type, props, callbacks) {
        props = props || {};
        if (!props.id) {
            elementSeq++;
            props.id = 'el' + elementSeq;
        }
        props.t = type;
        if (callbacks) elementCallbacks[String(props.id)] = callbacks;
        return props;
    }

    function normalizeItems(items) {
        var out = [];
        if (!items) return out;
        for (var i = 0; i < items.length; i++) {
            var item = items[i];
            if (typeof item === 'string') out.push({ text: item });
            else if (item && typeof item === 'object') out.push({
                text: textOf(item.text),
                subtitle: item.subtitle === undefined ? null : textOf(item.subtitle),
                danger: !!item.danger
            });
        }
        return out;
    }

    var ui = {
        toast: function (text) {
            call('toast', { text: textOf(text) });
        },
        bulletin: function (options) {
            options = options || {};
            call('bulletin', {
                text: textOf(options.text),
                subtitle: options.subtitle === undefined ? null : textOf(options.subtitle),
                duration: options.duration === undefined ? null : options.duration,
                position: options.position === undefined ? null : options.position,
                button: options.button === undefined ? null : textOf(options.button)
            });
            return Promise.resolve('dismissed');
        },
        dialog: function (options) {
            options = options || {};
            return call('dialog', {
                title: options.title === undefined ? null : textOf(options.title),
                message: options.message === undefined ? null : textOf(options.message),
                positive: options.positive === undefined ? null : textOf(options.positive),
                negative: options.negative === undefined ? null : textOf(options.negative),
                neutral: options.neutral === undefined ? null : textOf(options.neutral)
            });
        },
        chooser: function (options) {
            options = options || {};
            return call('chooser', {
                title: options.title === undefined ? null : textOf(options.title),
                items: normalizeItems(options.items),
                selected: options.selected === undefined ? null : options.selected,
                multiple: !!options.multiple
            });
        },
        prompt: function (options) {
            options = options || {};
            return call('prompt', {
                title: textOf(options.title),
                hint: options.hint === undefined ? null : textOf(options.hint),
                value: options.value === undefined ? null : textOf(options.value),
                selectAll: !!options.selectAll
            });
        },
        getCurrentScreen: function () {
            return null;
        },
        onScreenChanged: function (callback) {
            if (typeof callback !== 'function') return disposeOf(function () {});
            screenListeners.push(callback);
            return disposeOf(function () {
                var index = screenListeners.indexOf(callback);
                if (index >= 0) screenListeners.splice(index, 1);
            });
        },
        openPage: function (page) {
            if (page && typeof page === 'object') {
                try { call('ui.openPage', { id: String(page.id || '') }); } catch (e) { logError(e); }
            }
        },
        header: function (text) {
            return element('header', { text: textOf(text) });
        },
        separator: function (text) {
            return element('separator', { text: text === undefined ? '' : textOf(text) });
        },
        check: function (options) {
            options = options || {};
            return element('check', {
                id: options.id,
                text: textOf(options.text),
                subtitle: options.subtitle === undefined ? null : textOf(options.subtitle),
                multiline: !!options.multiline,
                checked: !!options.checked
            }, {
                onChange: options.onChange,
                onClick: options.onClick,
                onSecondaryClick: options.onSecondaryClick
            });
        },
        button: function (options) {
            options = options || {};
            return element('button', {
                id: options.id,
                text: textOf(options.text),
                subtitle: options.subtitle === undefined ? null : textOf(options.subtitle),
                value: options.value === undefined ? null : textOf(options.value),
                multiline: !!options.multiline,
                danger: !!options.danger
            }, {
                onClick: options.onClick,
                onSecondaryClick: options.onSecondaryClick
            });
        },
        select: function (options) {
            options = options || {};
            return element('select', {
                id: options.id,
                text: textOf(options.text),
                multiline: !!options.multiline,
                items: normalizeItems(options.items),
                selected: Number(options.selected || 0),
                dialog: !!options.dialog
            }, {
                onChange: options.onChange,
                onSecondaryClick: options.onSecondaryClick
            });
        },
        slider: function (options) {
            options = options || {};
            return element('slider', {
                id: options.id,
                text: options.text === undefined ? '' : textOf(options.text),
                min: Number(options.min || 0),
                max: Number(options.max === undefined ? 100 : options.max),
                step: Number(options.step || 1),
                value: Number(options.value || 0),
                default: options.default === undefined ? null : Number(options.default)
            }, {
                onChange: options.onChange
            });
        },
        settingsPage: function (options) {
            options = options || {};
            var page = {
                id: 'page' + (++actionSeq),
                title: textOf(options.title),
                transient: !!options.transient,
                items: options.items,
                bottomButton: options.bottomButton,
                onClose: options.onClose,
                invalidate: function () {
                    try { call('settings.invalidate', {}); } catch (e) { logError(e); }
                }
            };
            return page;
        }
    };

    var icons = {
        common: function (name) { return { type: 'common', name: String(name) }; },
        svg: function (source) { return { type: 'svg', source: String(source) }; },
        animation: function (name) { return { type: 'animation', name: String(name) }; },
        customEmoji: function (id) { return { type: 'customEmoji', id: String(id) }; },
        sticker: function (options) { return { type: 'sticker', options: options }; },
        avatar: function (dialogId) { return { type: 'avatar', dialogId: Number(dialogId) }; }
    };

    global.__inu_settings_items = function () {
        elementSeq = 0;
        elementCallbacks = Object.create(null);
        if (!settingsPage) {
            return JSON.stringify({ title: '', items: [], bottomText: null });
        }
        var items = [];
        try {
            items = settingsPage.items ? settingsPage.items() : [];
        } catch (e) {
            logError(e);
            items = [];
        }
        var bottomText = settingsPage.bottomButton ? textOf(settingsPage.bottomButton.text) : null;
        return JSON.stringify({
            title: settingsPage.title || '',
            items: items || [],
            bottomText: bottomText
        });
    };

    global.__inu_settings_event = function (id, event, valueJson) {
        var callbacks = elementCallbacks[String(id)];
        if (!callbacks) return 'false';
        var value = parse(valueJson);
        var anchor = makeAnchor();
        try {
            if (event === 'change') {
                if (typeof callbacks.onChange === 'function') callbacks.onChange(value, anchor);
            } else if (event === 'click') {
                if (typeof callbacks.onClick === 'function') callbacks.onClick(anchor);
            } else if (event === 'secondary') {
                if (typeof callbacks.onSecondaryClick === 'function') callbacks.onSecondaryClick(anchor);
            }
        } catch (e) {
            logError(e);
            return 'false';
        }
        return 'true';
    };

    global.__inu_settings_bottom = function () {
        if (!settingsPage || !settingsPage.bottomButton) return 'false';
        try {
            settingsPage.bottomButton.onClick(makeAnchor());
            return 'true';
        } catch (e) {
            logError(e);
            return 'false';
        }
    };

    function registerSettings(page) {
        settingsPage = page;
        try { call('settings.registered', { value: true }); } catch (ignored) {}
        return disposeOf(function () {
            if (settingsPage === page) settingsPage = null;
            try { call('settings.registered', { value: false }); } catch (ignored) {}
        });
    }

    function registerAction(kind, options) {
        options = options || {};
        var id = options.id ? String(options.id) : 'action' + (++actionSeq);
        menuActions[kind + ':' + id] = options;
        return disposeOf(function () { delete menuActions[kind + ':' + id]; });
    }

    function registerTranslationProvider(provider) {
        if (!provider || !provider.id) throw new Error('Translation provider requires id');
        translationProviders[String(provider.id)] = provider;
        return disposeOf(function () { delete translationProviders[String(provider.id)]; });
    }

    var unsupported = function (name) {
        return function () {
            // Do not crash plugins that probe optional Inugram APIs.
            // Return undefined/null-like no-op so callers can feature-detect.
            if (typeof console !== 'undefined' && console.warn) {
                console.warn('inu.' + name + ' is not available in the FOSSGRAM JavaScript runtime');
            }
            return undefined;
        };
    };

    var inu = {
        info: {
            get id() { return info.id; },
            get name() { return info.name; },
            get version() { return info.version; },
            get appVersion() { return info.appVersion; },
            get sdkVersion() { return info.sdkVersion; },
            get dataDir() { return info.dataDir; }
        },
        ui: ui,
        icons: icons,
        localStorage: localStorage,
        storage: localStorage,
        onUnload: onUnload,
        onAppVisibilityChange: onAppVisibilityChange,
        registerSettings: registerSettings,
        registerGlobalAction: function (options) { return registerAction('global', options); },
        registerChatAction: function (options) { return registerAction('chat', options); },
        registerMessageAction: function (options) { return registerAction('message', options); },
        registerProfileAction: function (options) { return registerAction('profile', options); },
        registerTranslationProvider: registerTranslationProvider,
        registerTextEntity: function (options) {
            options = options || {};
            textEntities.push(options);
            return disposeOf(function () {
                var index = textEntities.indexOf(options);
                if (index >= 0) textEntities.splice(index, 1);
            });
        },
        onNewMessage: function (callback) {
            if (typeof callback !== 'function') return disposeOf(function () {});
            messageListeners.push({ kind: 'new', callback: callback });
            return disposeOf(function () { removeListener('new', callback); });
        },
        onMessageEdited: function (callback) {
            if (typeof callback !== 'function') return disposeOf(function () {});
            messageListeners.push({ kind: 'edited', callback: callback });
            return disposeOf(function () { removeListener('edited', callback); });
        },
        onMessageDeleted: function (callback) {
            if (typeof callback !== 'function') return disposeOf(function () {});
            messageListeners.push({ kind: 'deleted', callback: callback });
            return disposeOf(function () { removeListener('deleted', callback); });
        },
        onAccountsChanged: function (callback) {
            if (typeof callback !== 'function') return disposeOf(function () {});
            return disposeOf(function () {});
        },
        getCurrentScreen: ui.getCurrentScreen,
        onScreenChanged: ui.onScreenChanged,
        t: function (key) { return String(key); },
        invokeRpc: function () {
            return Promise.reject(new Error('inu.invokeRpc is not available in the FOSSGRAM JavaScript runtime'));
        },
        invokeRaw: function () {
            return Promise.reject(new Error('inu.invokeRaw is not available in the FOSSGRAM JavaScript runtime'));
        }
    };

    function removeListener(kind, callback) {
        for (var i = messageListeners.length - 1; i >= 0; i--) {
            if (messageListeners[i].kind === kind && messageListeners[i].callback === callback) {
                messageListeners.splice(i, 1);
            }
        }
    }

    inu.jvm = {
        cls: unsupported('jvm.cls'),
        defineClass: unsupported('jvm.defineClass'),
        instance: unsupported('jvm.instance'),
        loadClass: unsupported('jvm.loadClass')
    };
    inu.xposed = {
        hookAllOverloads: unsupported('xposed.hookAllOverloads'),
        hook: unsupported('xposed.hook'),
        hookMethod: unsupported('xposed.hookMethod'),
        findClass: unsupported('xposed.findClass')
    };

    global.inu = inu;
    global.crypto = global.crypto || {
        randomUUID: function () {
            var value = call('random.uuid');
            return value === undefined || value === null ? '' : String(value);
        },
        getRandomValues: function (array) {
            var n = array && array.length ? array.length : 0;
            for (var i = 0; i < n; i++) array[i] = Math.floor(Math.random() * 256);
            return array;
        }
    };
    global.localStorage = localStorage;
    global.setTimeout = setTimeout;
    global.clearTimeout = clearTimer;
    global.setInterval = setInterval;
    global.clearInterval = clearTimer;
    global.queueMicrotask = queueMicrotask;
    global.fetch = fetch;
    global.URL = URL;
    global.URLSearchParams = URLSearchParams;
    global.Headers = Headers;
    global.console = {
        log: function () { logArgs('info', arguments); },
        info: function () { logArgs('info', arguments); },
        warn: function () { logArgs('warn', arguments); },
        error: function () { logArgs('error', arguments); },
        debug: function () { logArgs('debug', arguments); }
    };

    function logArgs(level, args) {
        var parts = [];
        for (var i = 0; i < args.length; i++) {
            var value = args[i];
            parts.push(typeof value === 'string' ? value : String(value));
        }
        try { call('log', { level: level, message: parts.join(' ') }); } catch (ignored) {}
    }
})(this);
"""
}
