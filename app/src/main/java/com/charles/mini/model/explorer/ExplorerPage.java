package com.charles.mini.model.explorer;

public interface ExplorerPage extends ExplorerItem, Iterable<ExplorerItem> {

    void copyChildren(ExplorerPage page);

    boolean updateChild(ExplorerItem oldItem, ExplorerItem newItem);

    boolean removeChild(ExplorerItem item);

    void addChild(ExplorerItem item);


}
