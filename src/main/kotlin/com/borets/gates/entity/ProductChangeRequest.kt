package com.borets.gates.entity

import com.borets.addons.pna.entity.Part
import com.borets.addons.pna.entity.PartType
import com.borets.gates.entity.pcr.ChangeType
import com.borets.gates.entity.pcr.ChangesAppliedTo
import com.borets.gates.entity.pcr.FinancialImpact
import io.jmix.core.annotation.DeletedBy
import io.jmix.core.annotation.DeletedDate
import io.jmix.core.entity.annotation.JmixGeneratedValue
import io.jmix.core.metamodel.annotation.DependsOnProperties
import io.jmix.core.metamodel.annotation.InstanceName
import io.jmix.core.metamodel.annotation.JmixEntity
import io.jmix.core.security.CurrentAuthentication
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import java.util.*
import javax.annotation.PostConstruct
import javax.persistence.*

@JmixEntity
@Table(name = "GATES_PRODUCT_CHANGE_REQUEST", indexes = [
    Index(name = "IDX_PRODUCTCHANGEREQUEST", columnList = "AUTHOR_ID"),
    Index(name = "IDX_PRODUCTCHANGEREQUEST", columnList = "PART_ID")
])
@Entity(name = "gates_ProductChangeRequest")
open class ProductChangeRequest {
    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @Id
    var id: UUID? = null

    @DeletedBy
    @Column(name = "DELETED_BY")
    var deletedBy: String? = null

    @DeletedDate
    @Column(name = "DELETED_DATE")
    @Temporal(TemporalType.TIMESTAMP)
    var deletedDate: Date? = null

    @Column(name = "VERSION", nullable = false)
    @Version
    var version: Int? = null

    @CreatedBy
    @Column(name = "CREATED_BY")
    var createdBy: String? = null

    @CreatedDate
    @Column(name = "CREATED_DATE")
    @Temporal(TemporalType.TIMESTAMP)
    var createdDate: Date? = null

    @LastModifiedBy
    @Column(name = "LAST_MODIFIED_BY")
    var lastModifiedBy: String? = null

    @LastModifiedDate
    @Column(name = "LAST_MODIFIED_DATE")
    @Temporal(TemporalType.TIMESTAMP)
    var lastModifiedDate: Date? = null

    @Column(name = "NUMBER_")
    var number: String? = null

    @JoinColumn(name = "AUTHOR_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    var author: User? = null

    @Column(name = "CHANGE_NATURE")
    private var changeNature: String? = ChangeType.INFO.id

    @Column(name = "TITLE")
    var title: String? = null

    @Column(name = "DESCRIPTION")
    @Lob
    var description: String? = null

    @Column(name = "PART_TYPE")
    private var partType: Int? = null

    @JoinColumn(name = "PART_ID")
    @ManyToOne(fetch = FetchType.LAZY)
    var part: Part? = null

    @Column(name = "IMPACT")
    private var impact: Int? = null

    @Lob
    @Column(name = "IMPACT_DESCRIPTION")
    var impactNote: String? = null

    @Column(name = "FUTURE_IMPACT")
    private var futureImpact: Int? = null

    @Column(name = "FUTURE_IMPACT_NOTE")
    @Lob
    var futureImpactNote: String? = null

    @Column(name = "RISK_TO_BUSINESS")
    var riskOfBusiness: Boolean? = false

    @Column(name = "RISK_NOTE")
    @Lob
    var riskNote: String? = null

    @Column(name = "UTILIZE_INVENTORY")
    var utilizeInventory: Boolean? = false

    @Column(name = "UTILIZE_INVENTORY_NOTE")
    @Lob
    var utilizeInventoryNote: String? = null

    @Column(name = "PRODUCT_IN_STOCK")
    var productInStock: Boolean? = false

    @Column(name = "REWORK_REQUIRED")
    var reworkRequired: Boolean? = false

    @Column(name = "CHANGE_APPLIED_TO")
    private var changeAppliedTo: String? = null

    fun setChangeNature(changeNature: ChangeType?) {
        this.changeNature = changeNature?.id
    }

    fun getChangeNature(): ChangeType? = changeNature?.let { ChangeType.fromId(it) }
    fun setPartType(partType: PartType?) {
        this.partType = partType?.id
    }

    fun getPartType(): PartType? = partType?.let { PartType.fromId(it) }
    fun setImpact(impact: FinancialImpact?) {
        this.impact = impact?.id
    }

    fun getImpact(): FinancialImpact? = impact?.let { FinancialImpact.fromId(it) }
    fun setFutureImpact(futureImpact: FinancialImpact?) {
        this.futureImpact = futureImpact?.id
    }

    fun getFutureImpact(): FinancialImpact? = futureImpact?.let { FinancialImpact.fromId(it) }
    fun setChangeAppliedTo(changeAppliedTo: ChangesAppliedTo?) {
        this.changeAppliedTo = changeAppliedTo?.id
    }

    fun getChangeAppliedTo(): ChangesAppliedTo? = changeAppliedTo?.let { ChangesAppliedTo.fromId(it) }

    @PostConstruct
    open fun postConstruct(currentAuthentication: CurrentAuthentication) {
        author = currentAuthentication.user as User
    }

    @InstanceName
    @DependsOnProperties("number", "title")
    open fun instanceName() : String {
        return if (number != null) {
            "$number -- $title"
        }
        else "New Product Change Request"
    }
}