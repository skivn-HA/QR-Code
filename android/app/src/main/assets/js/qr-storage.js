(function(global) {
    'use strict';

    const FAVORITES_KEY = 'qr_favorites';
    const FOLDERS_KEY = 'qr_favorite_folders';

    function loadFavorites() {
        try {
            const list = JSON.parse(localStorage.getItem(FAVORITES_KEY) || '[]');
            return Array.isArray(list) ? list : [];
        } catch (e) {
            return [];
        }
    }

    function saveFavorites(list) {
        localStorage.setItem(FAVORITES_KEY, JSON.stringify(list));
    }

    function loadFolders() {
        try {
            const list = JSON.parse(localStorage.getItem(FOLDERS_KEY) || '[]');
            return Array.isArray(list) ? list : [];
        } catch (e) {
            return [];
        }
    }

    function saveFolders(list) {
        localStorage.setItem(FOLDERS_KEY, JSON.stringify(list));
    }

    function folderIdOf(fav) {
        return fav && fav.folderId ? fav.folderId : null;
    }

    function newId(prefix) {
        return prefix + Date.now() + '_' + Math.random().toString(36).slice(2, 8);
    }

    function findFavoriteByText(text) {
        const trimmed = text.trim();
        return loadFavorites().find(f => f.text === trimmed) || null;
    }

    function addFavorite(name, text, meta) {
        const trimmed = text.trim();
        const trimmedName = name.trim();
        if (!trimmed || !trimmedName) return null;
        const kind = meta && meta.kind === 'barcode' ? 'barcode' : (meta && meta.kind === 'qr' ? 'qr' : '');
        const barcodeFormat = meta && meta.barcodeFormat ? meta.barcodeFormat : '';

        const list = loadFavorites();
        const existing = list.find(f => f.text === trimmed);
        if (existing) {
            existing.name = trimmedName;
            existing.updatedAt = Date.now();
            if (kind) existing.kind = kind;
            if (kind === 'barcode' && barcodeFormat) existing.barcodeFormat = barcodeFormat;
            if (kind === 'qr') delete existing.barcodeFormat;
            saveFavorites(list);
            return existing;
        }

        const favorite = {
            id: newId('fav_'),
            name: trimmedName,
            text: trimmed,
            createdAt: Date.now()
        };
        if (kind) favorite.kind = kind;
        if (kind === 'barcode' && barcodeFormat) favorite.barcodeFormat = barcodeFormat;
        list.unshift(favorite);
        saveFavorites(list);
        return favorite;
    }

    function removeFavorite(id) {
        const list = loadFavorites().filter(f => f.id !== id);
        saveFavorites(list);
    }

    function defaultFavoriteName(text) {
        const trimmed = text.trim();
        if (trimmed.length <= 40) return trimmed;
        return trimmed.slice(0, 37) + '...';
    }

    function createFolder(name) {
        const trimmed = name.trim();
        if (!trimmed) return null;
        const folders = loadFolders();
        const folder = {
            id: newId('fld_'),
            name: trimmed,
            createdAt: Date.now()
        };
        folders.push(folder);
        saveFolders(folders);
        return folder;
    }

    function renameFolder(id, name) {
        const trimmed = name.trim();
        if (!trimmed) return null;
        const folders = loadFolders();
        const folder = folders.find(f => f.id === id);
        if (!folder) return null;
        folder.name = trimmed;
        saveFolders(folders);
        return folder;
    }

    function removeFolder(id) {
        saveFolders(loadFolders().filter(f => f.id !== id));
        const list = loadFavorites();
        const released = [];
        const unsorted = [];
        const filed = [];
        list.forEach(fav => {
            if (fav.folderId === id) {
                delete fav.folderId;
                released.push(fav);
            } else if (!fav.folderId) {
                unsorted.push(fav);
            } else {
                filed.push(fav);
            }
        });
        saveFavorites(released.concat(unsorted, filed));
    }

    function moveFavorite(id, folderId) {
        const target = folderId || null;
        if (target && !loadFolders().some(f => f.id === target)) return false;
        const list = loadFavorites();
        const index = list.findIndex(f => f.id === id);
        if (index < 0 || folderIdOf(list[index]) === target) return false;
        const [item] = list.splice(index, 1);
        if (target) item.folderId = target;
        else delete item.folderId;
        if (!target) {
            list.unshift(item);
        } else {
            const first = list.findIndex(f => f.folderId === target);
            if (first === -1) list.push(item);
            else list.splice(first, 0, item);
        }
        saveFavorites(list);
        return true;
    }

    function setGroupOrder(folderId, orderedIds) {
        const target = folderId || null;
        const list = loadFavorites();
        const group = list.filter(f => folderIdOf(f) === target);
        if (!orderedIds || group.length !== orderedIds.length) return;
        const byId = new Map(group.map(f => [f.id, f]));
        if (orderedIds.some(id => !byId.has(id))) return;
        let n = 0;
        saveFavorites(list.map(f => {
            if (folderIdOf(f) !== target) return f;
            return byId.get(orderedIds[n++]);
        }));
    }

    function moveFavoriteBy(id, delta) {
        const list = loadFavorites();
        const fav = list.find(f => f.id === id);
        if (!fav) return;
        const ids = list.filter(f => folderIdOf(f) === folderIdOf(fav)).map(f => f.id);
        const pos = ids.indexOf(id);
        const next = pos + delta;
        if (pos < 0 || next < 0 || next >= ids.length) return;
        const reordered = ids.slice();
        const [item] = reordered.splice(pos, 1);
        reordered.splice(next, 0, item);
        setGroupOrder(folderIdOf(fav), reordered);
    }

    function setFolderOrder(orderedIds) {
        const folders = loadFolders();
        if (!orderedIds || folders.length !== orderedIds.length) return;
        const byId = new Map(folders.map(f => [f.id, f]));
        if (orderedIds.some(id => !byId.has(id))) return;
        saveFolders(orderedIds.map(id => byId.get(id)));
    }

    function moveFolderBy(id, delta) {
        const folders = loadFolders();
        const pos = folders.findIndex(f => f.id === id);
        const next = pos + delta;
        if (pos < 0 || next < 0 || next >= folders.length) return;
        const ids = folders.map(f => f.id);
        const [item] = ids.splice(pos, 1);
        ids.splice(next, 0, item);
        setFolderOrder(ids);
    }

    global.QRStorage = {
        loadFavorites,
        saveFavorites,
        loadFolders,
        findFavoriteByText,
        addFavorite,
        removeFavorite,
        defaultFavoriteName,
        createFolder,
        renameFolder,
        removeFolder,
        moveFavorite,
        moveFavoriteBy,
        moveFolderBy,
        setGroupOrder,
        setFolderOrder
    };
})(window);
