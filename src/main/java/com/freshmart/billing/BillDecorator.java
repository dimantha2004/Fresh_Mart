package com.freshmart.billing;

import com.freshmart.model.Category;

import java.math.BigDecimal;
import java.util.Map;

/** The base decorator: passes every call to the wrapped bill. Subclasses change only their step. */
public abstract class BillDecorator implements BillComponent {
    protected final BillComponent wrapped;

    protected BillDecorator(BillComponent wrapped) { this.wrapped = wrapped; }

    @Override
    public BigDecimal amount() { return wrapped.amount(); }

    @Override
    public Map<Category, BigDecimal> categorySubtotals() { return wrapped.categorySubtotals(); }

    @Override
    public BigDecimal discountFor(Category category) { return wrapped.discountFor(category); }

    @Override
    public BigDecimal discountTotal() { return wrapped.discountTotal(); }

    @Override
    public BigDecimal deliveryFee() { return wrapped.deliveryFee(); }

    @Override
    public BigDecimal taxFor(Category category) { return wrapped.taxFor(category); }

    @Override
    public BigDecimal taxTotal() { return wrapped.taxTotal(); }
}
