/*
 * Copyright 2022 CyrilFeng
 * 
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *  http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.github.qcalculator.core.discount;
import com.github.qcalculator.core.model.common.DiscountContext;
import com.github.qcalculator.core.model.common.DiscountWrapper;
import com.github.qcalculator.core.model.goods.GoodsItem;

import java.util.Map;

/**
 * 优惠计算器接口
 */
public interface Calculator<T extends GoodsItem> {

    /**
     * 根据当前订单上下文执行指定优惠，并返回执行后的订单价格。
     *
     * @param context 上下文
     * @param discountWrapper 当前优惠信息
     * @param records 参与优惠的商品记录，用于过滤
     * @param idx 活动在排列中的值
     * @param i 当前计算的索引下标。例如数组 {@code [9, 4, 6, 5]} 中，{@code i = 1} 时对应的 {@code idx = 4}
     * @return 执行优惠后的订单价格
     */
    long calcWrap(DiscountContext<T> context, DiscountWrapper discountWrapper, Map<Long, T> records, byte idx, int i);
}
