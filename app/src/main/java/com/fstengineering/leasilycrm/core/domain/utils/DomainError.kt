package com.fstengineering.leasilycrm.core.domain.utils

sealed interface DomainError : BaseError {
    enum class Amount : DomainError {
        Required,
    }

    enum class InteracaoDate : DomainError {
        Required,
    }

    enum class InteracaoTitle : DomainError {
        Required,
    }

    enum class AtendimentoOtherFields : DomainError {
        ClienteRequired,
        PreferredPeriodRequired,
        PreferredPeriodStartAndEndDatesAreTheSame,
        PreferredPeriodStartDateIsAfterEndDate,
    }

    enum class Neighborhood : DomainError {
        Required,
    }

    enum class ImovelProprietario : DomainError {
        Required,
    }

    enum class ImovelType : DomainError {
        Required,
    }

    enum class ImovelStreetAddress : DomainError {
        Required,
    }

    enum class ImovelPricePeriod : DomainError {
        Required,
        StartAndEndDatesAreTheSame,
        StartDateIsAfterEndDate,
        IsOverlappingOtherPricePeriod,
    }

    enum class ImovelPictureUri : DomainError {
        Required,
    }

    enum class EstadiaFileUri : DomainError {
        Required,
    }

    enum class EstadiaFileName : DomainError {
        Required,
    }

    enum class ProprietarioFileUri : DomainError {
        Required,
    }

    enum class ProprietarioFileName : DomainError {
        Required,
    }

    enum class ImovelOtherFields : DomainError {
        MoreThanOneMainPictureFile,
    }

    enum class ImovelSeaProximity : DomainError {
        ImovelSeaProximityInvalid,
    }

    enum class ImovelSeaProximityDistanceToSea : DomainError {
        Required,
    }

    enum class Name : DomainError {
        Required,
        LengthIsGreaterThan100Chars,
    }

    enum class Phone : DomainError {
        LengthIsGreaterThan20Chars,
    }

    enum class Email : DomainError {
        Invalid,
        LengthIsGreaterThan120Chars,
    }

    enum class PaymentKey : DomainError {
        LengthIsGreaterThan120Chars,
    }

    enum class EstadiaImovel : DomainError {
        Required,
    }

    enum class EstadiaCliente : DomainError {
        Required,
    }

    enum class EstadiaPeriod : DomainError {
        Required,
        StartAndEndDatesAreTheSame,
        StartDateIsAfterEndDate,
        Overbooking,
    }

    enum class EstadiaCheckInTime : DomainError {
        Required,
    }

    enum class EstadiaCheckOutTime : DomainError {
        Required,
    }

    enum class EstadiaCommission : DomainError {
        Required,
    }

    enum class Creci : DomainError {
        LengthIsGreaterThan8Chars,
    }
}
