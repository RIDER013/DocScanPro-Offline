package com.rider.docscanpro.scanner.capture

class MultiPageScanSession {
    private val mutablePages = mutableListOf<ScanPage>()
    val pages: List<ScanPage> get() = mutablePages.toList()
    fun add(page: ScanPage) { require(mutablePages.none { it.id == page.id }); mutablePages += page }
    fun remove(id: Long): Boolean = mutablePages.removeAll { it.id == id }
    fun move(from: Int, to: Int) {
        require(from in mutablePages.indices && to in mutablePages.indices)
        val page=mutablePages.removeAt(from); mutablePages.add(to,page)
    }
    fun clear() = mutablePages.clear()
}
